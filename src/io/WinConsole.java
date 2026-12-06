package io;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

import core.GameLog;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

/**
 * PowerShell·cmd 창(conhost)과 Windows Terminal을 게임에 맞게 준비한다.
 * 화면 제어 문자(VT)를 켜야 전체 화면을 그릴 수 있고, 코드 페이지가 UTF-8이어야 한글과 선 문자가 깨지지 않는다.
 * kernel32 를 외부 함수 API(JDK 22 이상)로 부르므로 이 파일만 --release 22 로 컴파일한다(build.sh).
 */
public final class WinConsole implements ConsoleSetup {
    private static final int STD_INPUT_HANDLE = -10, STD_OUTPUT_HANDLE = -11;
    private static final int ENABLE_PROCESSED_OUTPUT = 0x0001;
    private static final int ENABLE_VIRTUAL_TERMINAL_PROCESSING = 0x0004;
    private static final int ENABLE_QUICK_EDIT_MODE = 0x0040, ENABLE_EXTENDED_FLAGS = 0x0080;
    private static final int CP_UTF8 = 65001;


    private final MethodHandle setMode, setCp, setOutCp, bufferInfo, getMode, setBuffer, processList;
    private final MemorySegment out, in;
    private final int savedMode, savedCp, savedOutCp;
    private final boolean vt;
    private int savedInMode = -1;
    private boolean restored;

    private WinConsole(MethodHandle[] h, MemorySegment out, MemorySegment in, int savedMode, int savedCp, int savedOutCp,
                       boolean vt) {
        this.setMode = h[0];
        this.setCp = h[1];
        this.setOutCp = h[2];
        this.bufferInfo = h[3];
        this.getMode = h[4];
        this.setBuffer = h[5];
        this.processList = h[6];
        this.out = out;
        this.in = in;
        this.savedMode = savedMode;
        this.savedCp = savedCp;
        this.savedOutCp = savedOutCp;
        this.vt = vt;
    }

    /** 출력이 콘솔이 아니면(파일·파이프) null. */
    public static WinConsole open() throws Throwable {
        Linker linker = Linker.nativeLinker();
        SymbolLookup k32 = SymbolLookup.libraryLookup("kernel32", Arena.global());
        MethodHandle getStdHandle = fn(linker, k32, "GetStdHandle", FunctionDescriptor.of(ADDRESS, JAVA_INT));
        MethodHandle getMode = fn(linker, k32, "GetConsoleMode", FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
        MethodHandle setMode = fn(linker, k32, "SetConsoleMode", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
        MethodHandle getCp = fn(linker, k32, "GetConsoleCP", FunctionDescriptor.of(JAVA_INT));
        MethodHandle getOutCp = fn(linker, k32, "GetConsoleOutputCP", FunctionDescriptor.of(JAVA_INT));
        MethodHandle setCp = fn(linker, k32, "SetConsoleCP", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
        MethodHandle setOutCp = fn(linker, k32, "SetConsoleOutputCP", FunctionDescriptor.of(JAVA_INT, JAVA_INT));
        MethodHandle info = fn(linker, k32, "GetConsoleScreenBufferInfo",
            FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
        // COORD(짧은 정수 두 개)는 값으로 넘기면 4바이트 정수 하나와 같다.
        MethodHandle setBuffer = fn(linker, k32, "SetConsoleScreenBufferSize",
            FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
        MethodHandle processList = fn(linker, k32, "GetConsoleProcessList",
            FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));

        MemorySegment out = (MemorySegment) getStdHandle.invoke(STD_OUTPUT_HANDLE);
        MemorySegment in = (MemorySegment) getStdHandle.invoke(STD_INPUT_HANDLE);
        int mode;
        try (Arena a = Arena.ofConfined()) {
            MemorySegment m = a.allocate(JAVA_INT);
            if ((int) getMode.invoke(out, m) == 0) return null;
            mode = m.get(JAVA_INT, 0);
        }
        int cp = (int) getCp.invoke();
        int outCp = (int) getOutCp.invoke();
        boolean vt = (int) setMode.invoke(out, mode | ENABLE_PROCESSED_OUTPUT | ENABLE_VIRTUAL_TERMINAL_PROCESSING) != 0;
        int inOk = (int) setCp.invoke(CP_UTF8);
        int outOk = (int) setOutCp.invoke(CP_UTF8);
        if (inOk == 0 || outOk == 0) {
            setMode.invoke(out, mode);
            return null;
        }
        var handles = new MethodHandle[] {setMode, setCp, setOutCp, info, getMode, setBuffer, processList};
        return new WinConsole(handles, out, in, mode, cp, outCp, vt);
    }

    private static MethodHandle fn(Linker linker, SymbolLookup lib, String name, FunctionDescriptor fd) {
        return linker.downcallHandle(lib.find(name).orElseThrow(), fd);
    }

    @Override
    public boolean vt() { return vt; }

    /** CONSOLE_SCREEN_BUFFER_INFO 의 srWindow(보이는 영역)로 창 크기를 잰다. 스크롤 버퍼 크기가 아니다. */
    @Override
    public int[] size() {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment csbi = a.allocate(22, 2);
            if ((int) bufferInfo.invoke(out, csbi) == 0) return new int[] {0, 0};
            int left = csbi.get(JAVA_SHORT, 10), top = csbi.get(JAVA_SHORT, 12);
            int right = csbi.get(JAVA_SHORT, 14), bottom = csbi.get(JAVA_SHORT, 16);
            return new int[] {right - left + 1, bottom - top + 1};
        } catch (Throwable e) {
            return new int[] {0, 0};
        }
    }

    @Override
    public synchronized void fullScreen() {
        quickEditOff();
        hideScrollbar();
    }

    /** 창을 누르면 선택 모드가 되어 출력이 멈춘다. 게임 중에는 끈다. */
    private void quickEditOff() {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment m = a.allocate(JAVA_INT);
            if ((int) getMode.invoke(in, m) == 0) return;
            int mode = m.get(JAVA_INT, 0);
            if ((int) setMode.invoke(in, (mode | ENABLE_EXTENDED_FLAGS) & ~ENABLE_QUICK_EDIT_MODE) != 0) savedInMode = mode;
        } catch (Throwable e) {
            GameLog.write("console quick-edit " + e);
        }
    }

    /**
     * 게임만 쓰는 창(LGTM.bat이 연 창처럼 이 콘솔에 붙은 프로세스가 하나뿐)이면 스크롤 버퍼를 창 크기로 줄여 스크롤바를 없앤다.
     * 사용자가 쓰던 PowerShell·cmd 창에서는 지난 출력이 지워지므로 하지 않는다.
     */
    private void hideScrollbar() {
        try (Arena a = Arena.ofConfined()) {
            MemorySegment ids = a.allocate(JAVA_INT, 4);
            if ((int) processList.invoke(ids, 4) != 1) return;
            int[] s = size();
            if (s[0] <= 0 || s[1] <= 0) return;
            if ((int) setBuffer.invoke(out, (s[1] << 16) | (s[0] & 0xFFFF)) != 0)
                GameLog.write("console buffer -> " + s[0] + "x" + s[1]);
        } catch (Throwable e) {
            GameLog.write("console buffer " + e);
        }
    }

    @Override
    public synchronized void restore() {
        if (restored) return;
        restored = true;
        try {
            setMode.invoke(out, savedMode);
            if (savedInMode >= 0) setMode.invoke(in, savedInMode | ENABLE_EXTENDED_FLAGS);
            setCp.invoke(savedCp);
            setOutCp.invoke(savedOutCp);
        } catch (Throwable ignored) {
            // 끝나는 길이라 더 할 일이 없다.
        }
    }
}

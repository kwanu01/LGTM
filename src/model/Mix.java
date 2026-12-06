package model;

import core.GameConfig;
import java.util.List;
import java.util.Random;

/**
 * 한 면접의 역할 구성. 기본은 부풀린 이력·숨은 적임자·무난한 지원자 한 명씩이고, 가끔 구성이 흔들린다.
 * 등급은 그 판에서 고를 수 있던 가장 나은 사람을 기준으로 매기므로(Selection) 어느 구성이든 최고 등급이 가능하다.
 */
public enum Mix {
    STANDARD(Role.TRAP, Role.GEM, Role.BASE),
    TWO_TRAPS(Role.TRAP, Role.TRAP, Role.GEM),
    TWO_GEMS(Role.GEM, Role.GEM, Role.TRAP),
    NO_GEM(Role.TRAP, Role.BASE, Role.BASE),
    ALL_BASE(Role.BASE, Role.BASE, Role.BASE);

    private final List<Role> roles;

    Mix(Role... roles) { this.roles = List.of(roles); }

    public List<Role> roles() { return roles; }

    public long count(Role role) { return roles.stream().filter(x -> x == role).count(); }

    /** GameConfig 의 비율대로 하나를 고른다. */
    public static Mix pick(Random r) {
        double x = r.nextDouble();
        if ((x -= GameConfig.MIX_STANDARD) < 0) return STANDARD;
        if ((x -= GameConfig.MIX_TWO_TRAPS) < 0) return TWO_TRAPS;
        if ((x -= GameConfig.MIX_TWO_GEMS) < 0) return TWO_GEMS;
        if ((x -= GameConfig.MIX_NO_GEM) < 0) return NO_GEM;
        return ALL_BASE;
    }
}

package model;

/**
 * 채용자가 90일 안에 일터에서 겪는 사건(2026-12-05 사용자 선택). 어떤 사건이 생기는지는 채용자의 역할이 정한다.
 * text 는 90일 이야기 줄거리에 넣는 한 줄, label 은 면접 복기에 쓰는 짧은 이름, legal 은 영업정지·경찰·노동청·감찰 조사로 번진 일이다.
 */
public record Incident(Role role, String text, String label, boolean legal) {}

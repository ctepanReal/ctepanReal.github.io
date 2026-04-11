package ru.ctepan.cases.model;

import java.util.List;

public record CaseReward(String displayName, double chance, List<String> commands) {
}

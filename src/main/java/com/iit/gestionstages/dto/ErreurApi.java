package com.iit.gestionstages.dto;

import java.util.Map;

public record ErreurApi(String message, Map<String, String> champs) {
}

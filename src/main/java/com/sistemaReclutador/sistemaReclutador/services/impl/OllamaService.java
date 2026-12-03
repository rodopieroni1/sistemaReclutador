package com.sistemaReclutador.sistemaReclutador.services.impl;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class OllamaService {

	/*
	 * Recibe un texto (prompt). Lo envía a http://localhost:11434/api/generate. Le
	 * indica que utilice qwen2.5:3b. Espera la respuesta. Devuelve el texto
	 * generado por Qwen.
	 */
	@Value("${carina.ollama.url}")
	private String ollamaUrl;

	@Value("${carina.ollama.model}")
	private String modelo;
	
	private final RestTemplate restTemplate = new RestTemplate();

	public String generarRespuesta(String prompt) {

		if (prompt == null || prompt.isBlank()) {
			throw new IllegalArgumentException("El texto para analizar no puede estar vacío.");
		}

		String url = ollamaUrl + "/api/generate";

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		Map<String, Object> solicitud = new HashMap<>();
		solicitud.put("model", modelo);
		solicitud.put("prompt", prompt);
		solicitud.put("stream", false);

		HttpEntity<Map<String, Object>> entidad = new HttpEntity<>(solicitud, headers);

		Map<?, ?> respuesta = restTemplate.postForObject(url, entidad, Map.class);

		if (respuesta == null || respuesta.get("response") == null) {
			throw new IllegalStateException("Ollama no devolvió una respuesta válida.");
		}

		String contenido = respuesta.get("response").toString();

		if (contenido.isBlank()) {
			throw new IllegalStateException("Ollama devolvió una respuesta vacía.");
		}

		return contenido;
	}
}
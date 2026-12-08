
package com.sistemaReclutador.sistemaReclutador.services.impl;

import org.springframework.stereotype.Service;

import com.sistemaReclutador.sistemaReclutador.dto.CvAnalisisDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class CarinaAIService {

	private final CvExtractorService cvExtractorService;
	private final OllamaService ollamaService;
	private final ObjectMapper objectMapper;

	public CvAnalisisDTO analizarCv(String documentoUrl) throws Exception {

		// 1. Extraer el texto del CV
		String texto = cvExtractorService.extraerTexto(documentoUrl);

		if (texto == null || texto.isBlank()) {
			throw new IllegalArgumentException("El CV no contiene texto para analizar.");
		}

		System.out.println("========== TEXTO EXTRAÍDO DEL CV ==========");
		System.out.println(texto);
		System.out.println("===========================================");

		// 2. Preparar las instrucciones para la IA

		String prompt = """
				Analiza el siguiente curriculum vitae.

				Organiza exclusivamente la información que aparece
				en el documento en estas cinco categorías:

				1. experienciasLaborales
				2. habilidades
				3. formacion Academica
				4. certificaciones
				5. idiomas

				REGLAS OBLIGATORIAS:

				- No incluyas teléfonos, domicilios, correos electrónicos, ni enlaces personales como habilidades.
				- Diferencia experiencia laboral de formación académica.
				- Los cursos y capacitaciones deben ir en certificaciones.
				- Los idiomas deben incluirse solamente si están mencionados.
				- No repitas experiencias, estudios, cursos ni habilidades.
				- Si una experiencia, habilidad, formacionAcademica, certificaciones, o idioma o aparece varias veces, inclúyela una sola vez.
				- Conserva los datos y descripciones relevantes del CV.
				- Si una categoría no tiene información, devuelve una lista vacía.

				FORMATO DE RESPUESTA:

				MUY IMPORTANTE:
				Todas las categorías deben contener exclusivamente
				listas de textos (String).
				No utilices objetos JSON.
				No agregues propiedades como titulo, empresa, descripcion,
				escuela o fecha.
				Cada experiencia laboral debe resumirse en un único texto.
				Cada formación académica debe resumirse en un único texto.

				RESPONDE EXCLUSIVAMENTE CON JSON VÁLIDO.

				Utiliza exactamente esta estructura:

				{
				  "experienciasLaborales": [],
				  "habilidades": [],
				  "formacionAcademica": [],
				  "certificaciones": [],
				  "idiomas": []
				}

				CURRICULUM VITAE:
				""" + texto;

		// 3. Enviar el texto a Ollama
		String respuestaIA = ollamaService.generarRespuesta(prompt);

		System.out.println("========== RESPUESTA DE OLLAMA ==========");
		System.out.println(respuestaIA);
		System.out.println("=========================================");

		// 4. Obtener el JSON de la respuesta
		int inicio = respuestaIA.indexOf("{");
		int fin = respuestaIA.lastIndexOf("}");

		if (inicio < 0 || fin < inicio) {
			throw new IllegalStateException("La IA no devolvió un JSON válido.");
		}

		String json = respuestaIA.substring(inicio, fin + 1);

		// 5. Convertir el JSON al DTO
		CvAnalisisDTO analisis = objectMapper.readValue(json, CvAnalisisDTO.class);

		// 6. Dejar inicializadas las categorías vacías
		if (analisis.getExperienciasLaborales() == null)
			analisis.setExperienciasLaborales(new ArrayList<>());

		if (analisis.getHabilidades() == null)
			analisis.setHabilidades(new ArrayList<>());

		if (analisis.getFormacionAcademica() == null)
			analisis.setFormacionAcademica(new ArrayList<>());

		if (analisis.getCertificaciones() == null)
			analisis.setCertificaciones(new ArrayList<>());

		if (analisis.getIdiomas() == null)
			analisis.setIdiomas(new ArrayList<>());

		// 7. Devolver el resultado
		return analisis;
	}
}

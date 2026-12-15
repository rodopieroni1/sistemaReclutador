package com.sistemaReclutador.sistemaReclutador.services.impl;

import java.text.Normalizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import com.sistemaReclutador.sistemaReclutador.dto.OfertaAnalisisDTO;
import com.sistemaReclutador.sistemaReclutador.dto.RequisitoAnalisisDTO;
import com.sistemaReclutador.sistemaReclutador.entities.Oferta;

import lombok.RequiredArgsConstructor;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RequiredArgsConstructor
@Service
public class OfertaAnalizadorService {

	private final OllamaService ollamaService;
	private final ObjectMapper objectMapper;

	public OfertaAnalisisDTO analizar(Oferta oferta) {

		if (oferta == null) {
			throw new IllegalArgumentException("La oferta no puede ser nula.");
		}

		OfertaAnalisisDTO resultado = new OfertaAnalisisDTO();

		resultado.setNombreOferta(oferta.getNombreOferta());
		resultado.setDescripcion(limpiarHtml(oferta.getDescripcionOferta()));

		resultado.setModalidad(oferta.getModalidad() != null ? oferta.getModalidad().toString() : null);

		resultado.setLocalidad(oferta.getLocalidadTrabajo());
		resultado.setProvincia(oferta.getProvinciaTrabajo());
		resultado.setPais(oferta.getPaisTrabajo());

		resultado.setRequisitosObligatorios(new ArrayList<>());
		resultado.setRequisitosDeseables(new ArrayList<>());
		resultado.setHabilidadesRequeridas(new ArrayList<>());
		resultado.setFormacionRequerida(new ArrayList<>());
		resultado.setExperienciaRequerida(new ArrayList<>());

		resultado.setRequisitosObligatoriosCategorizados(new ArrayList<>());
		resultado.setRequisitosDeseablesCategorizados(new ArrayList<>());

		// clasificarDescripcion(resultado);
		analizarRequisitosConIA(resultado);

		return resultado;
	}

	private void analizarRequisitosConIA(OfertaAnalisisDTO resultado) {


String prompt = """
        Analiza la siguiente oferta laboral e identifica TODOS sus requisitos.

        Devuelve exclusivamente JSON válido, sin explicaciones,
        sin Markdown y sin bloques de código.

        ESTRUCTURA OBLIGATORIA:

        {
          "requisitos": [
            {
              "descripcionOriginal": "Texto exacto del requisito",
              "categoria": "FORMACION",
              "condicion": "OBLIGATORIO"
            }
          ]
        }

        CATEGORÍAS PERMITIDAS:
        - FORMACION: títulos, carreras y estudios.
        - EXPERIENCIA: años, puestos, tareas y experiencia profesional.
        - HABILIDADES: conocimientos, capacidades y aptitudes.
        - CERTIFICACIONES: matrículas, licencias y habilitaciones.
        - IDIOMAS: idiomas y niveles.
        - OTROS: requisitos que no correspondan a las anteriores.

        CONDICIONES PERMITIDAS:
        - OBLIGATORIO
        - DESEABLE

        REGLAS DE EXTRACCIÓN:

        1. Recorre la oferta completa, desde el principio hasta el final.
        2. Extrae todos los requisitos enumerados en cada sección.
        3. Cada requisito debe generar un objeto independiente.
        4. No omitas requisitos aunque sean repetidos o similares.
        5. No combines varios requisitos en uno solo.
        6. Conserva el texto original de cada requisito.
        7. No inventes ni completes información.
        8. No elimines requisitos por considerarlos equivalentes.
        9. No asignes grupos de equivalencia. Esa tarea se realizará después.

        REGLAS PARA DETERMINAR LA CONDICIÓN:

        - "Requisitos obligatorios": OBLIGATORIO.
        - "Requisitos excluyentes": OBLIGATORIO.
        - "Requisitos deseables": DESEABLE.
        - "Requisitos no excluyentes": DESEABLE.
        - "Formación requerida": OBLIGATORIO por defecto.
        - "Experiencia requerida": OBLIGATORIO por defecto.
        - "Habilidades requeridas": OBLIGATORIO por defecto.

        IMPORTANTE:
        Las expresiones "se valorará", "se valorarán",
        "preferentemente" y "será un plus" convierten únicamente
        ese requisito en DESEABLE, aunque aparezca dentro de una
        sección cuyo valor predeterminado sea OBLIGATORIO.

        REGLAS DE CLASIFICACIÓN:

        1. Clasifica cada requisito según su contenido.
        2. La experiencia laboral nunca es FORMACION.
        3. Los conocimientos y capacidades son HABILIDADES,
           salvo que describan experiencia laboral concreta.
        4. No confundas la categoría con la condición.
        5. No agrupes ni elimines requisitos repetidos.
		6. Todo requisito que mencione "experiencia en",
		   "experiencia mínima", "años de experiencia"
		   o tareas laborales realizadas debe clasificarse
		   como EXPERIENCIA.
		
		7. No clasifiques experiencia profesional como HABILIDADES,
		   aunque mencione un área de conocimiento.
		
		8. Los cursos, capacitaciones y formación complementaria
		   deben clasificarse como FORMACION.
		
		9. Reserva HABILIDADES para conocimientos, herramientas,
		   competencias y aptitudes, sin exigir experiencia laboral.
        Antes de responder, verifica que hayas recorrido todas
        las secciones de la oferta y que ningún requisito enumerado
        haya quedado afuera.

        Si no existen requisitos, devuelve:
        {"requisitos": []}

		VERIFICACIÓN OBLIGATORIA POR SECCIÓN:
		
		Debes revisar individualmente todas las secciones de la oferta.
		
		No finalices el análisis al encontrar los primeros requisitos.
		
		Presta especial atención a las secciones:
		- Requisitos obligatorios.
		- Requisitos deseables.
		- Formación requerida.
		- Experiencia requerida.
		- Habilidades requeridas.
		
		Extrae también todos los elementos de "Habilidades requeridas",
		incluidos conocimientos técnicos, herramientas, comunicación,
		organización, trabajo en equipo y aptitudes personales.
		
		Antes de generar el JSON, comprueba que cada elemento
		enumerado en cada sección tenga su propio objeto.
		
		No omitas una sección completa ni reduzcas su contenido.

        OFERTA LABORAL:

        """ + resultado.getDescripcion();

		
		System.out.println("========== DESCRIPCION ENVIADA A IA ==========");
		System.out.println(resultado.getDescripcion());
		String respuesta = ollamaService.generarRespuesta(prompt);
		System.out.println("========== RESPUESTA IA OFERTA ==========");
		System.out.println(respuesta);
		System.out.println("==========================================");
		try {
			try {
				JsonNode raiz = objectMapper.readTree(respuesta);
				JsonNode requisitos = raiz.path("requisitos");

				if (!requisitos.isArray()) {
					throw new IllegalStateException("La IA no devolvió una lista válida de requisitos.");
				}
				int contadorGrupos = 1;
				for (JsonNode nodo : requisitos) {

					String descripcion = nodo.path("descripcionOriginal").asText("").trim();
					String categoria = nodo.path("categoria").asText("").trim().toUpperCase();
					String condicion = nodo.path("condicion").asText("").trim().toUpperCase();
					
					if (descripcion.isBlank()) {
					    continue;
					}

					String grupo = "G" + contadorGrupos++;

					if (!List.of("FORMACION", "EXPERIENCIA", "HABILIDADES", "CERTIFICACIONES", "IDIOMAS", "OTROS")
							.contains(categoria)) {
						continue;
					}

					if (!List.of("OBLIGATORIO", "DESEABLE").contains(condicion)) {
						continue;
					}

					agregarRequisito(resultado, descripcion, categoria, condicion, grupo);
				}

			} catch (Exception e) {
				throw new RuntimeException("Error al interpretar el JSON de Ollama.", e);
			}

		} catch (Exception e) {
			throw new RuntimeException("Error al interpretar el JSON de Ollama.", e);
		}
	}

	private void clasificarDescripcion(OfertaAnalisisDTO resultado) {
		String descripcion = resultado.getDescripcion();
		if (descripcion == null || descripcion.isBlank()) {
			return;
		}

		List<String> lineas = descripcion.replaceAll("(?i)<br\\s*/?>", "\n")
				.replaceAll("(?i)</(p|li|ul|ol|div|h[1-6])>", "\n").replaceAll("<[^>]*>", "\n").replace("&nbsp;", " ")
				.replace("&amp;", "&").replace("&bull;", "•").lines().map(String::trim)
				.filter(linea -> !linea.isBlank()).toList();

		String condicionActual = "obligatorios";
		String categoriaActual = null;
		boolean dentroDeRequisitos = false;

		for (String linea : lineas) {
			String normalizada = normalizar(linea);
			// Ignorar los datos generales de la oferta.
			if (esDatoGeneral(normalizada)) {
				dentroDeRequisitos = false;
				categoriaActual = null;
				continue;
			}

			// La descripción general no es un requisito.
			if (normalizada.equals("descripcion de la oferta")) {
				dentroDeRequisitos = false;
				categoriaActual = null;
				continue;
			}

			// Detectar encabezados de condición.
			if (normalizada.equals("requisitos obligatorios") || normalizada.equals("requisitos excluyentes")) {

				condicionActual = "obligatorios";
				categoriaActual = null;
				dentroDeRequisitos = true;
				continue;
			}

			if (normalizada.equals("requisitos deseables") || normalizada.equals("requisitos no excluyentes")) {

				condicionActual = "deseables";
				categoriaActual = null;
				dentroDeRequisitos = true;
				continue;
			}

			// Detectar encabezados de categoría.
			String categoria = identificarCategoria(normalizada);

			if (categoria != null) {
				categoriaActual = categoria;
				dentroDeRequisitos = true;
				// Los encabezados "requeridos" implican
				// condición obligatoria por defecto.
				condicionActual = "obligatorios";
				continue;
			}

			// No analizar información que no pertenece
			// a una sección de requisitos.
			if (!dentroDeRequisitos) {
				continue;
			}

			// Cada requisito puede indicar su propia condición.
			String condicionDetectada = identificarCondicion(normalizada);

			String condicion = condicionDetectada != null ? condicionDetectada : condicionActual;

			// Si estamos en una sección genérica,
			// inferimos la categoría a partir del requisito.
			String categoriaFinal = categoriaActual != null ? categoriaActual : inferirCategoria(normalizada);

			agregarRequisito(resultado, limpiarRequisito(linea), categoriaFinal,
					"deseables".equals(condicion) ? "DESEABLE" : "OBLIGATORIO", null);
		}
	}

	private boolean esDatoGeneral(String texto) {

		return texto.equals("nombre de la oferta") || texto.equals("empresa") || texto.equals("localidad")
				|| texto.equals("modalidad");
	}

	private String identificarCondicion(String texto) {

		if (texto.contains("se valorara") || texto.contains("se valoraran") || texto.contains("deseable")
				|| texto.contains("no excluyente") || texto.contains("no excluyentes") || texto.contains("valorado")
				|| texto.contains("valorada")) {

			return "deseables";
		}

		if (texto.contains("obligatorio") || texto.contains("excluyente") || texto.contains("indispensable")) {

			return "obligatorios";
		}

		return null;
	}

	private String identificarCategoria(String texto) {

		if (texto.equals("formacion requerida") || texto.equals("formacion academica") || texto.equals("educacion")
				|| texto.equals("estudios")) {

			return "FORMACION";
		}

		if (texto.equals("experiencia requerida") || texto.equals("experiencia laboral")
				|| texto.equals("experiencia profesional")) {

			return "EXPERIENCIA";
		}

		if (texto.equals("habilidades requeridas") || texto.equals("habilidades") || texto.equals("competencias")) {

			return "HABILIDADES";
		}

		if (texto.equals("cursos") || texto.equals("certificaciones") || texto.equals("capacitaciones")) {

			return "CERTIFICACIONES";
		}

		if (texto.equals("idiomas") || texto.equals("lenguas")) {

			return "IDIOMAS";
		}

		return null;
	}

	private String inferirCategoria(String texto) {

		if (texto.contains("titulo") || texto.contains("universitario") || texto.contains("secundario")
				|| texto.contains("terciario") || texto.contains("licenciatura") || texto.contains("tecnicatura")
				|| texto.contains("formacion academica") || texto.contains("abogado") || texto.contains("procurador")) {

			return "FORMACION";
		}

		if (texto.contains("experiencia") || texto.contains("anos de experiencia") || texto.contains("antiguedad")) {

			return "EXPERIENCIA";
		}

		if (texto.contains("curso") || texto.contains("certificacion") || texto.contains("capacitacion")
				|| texto.contains("seminario") || texto.contains("taller")) {

			return "CERTIFICACIONES";
		}

		if (texto.contains("idioma") || texto.contains("ingles") || texto.contains("portugues")
				|| texto.contains("frances")) {

			return "IDIOMAS";
		}

		// Los conocimientos, capacidades y competencias
		// se clasifican como habilidades.
		return "HABILIDADES";
	}

	private String limpiarHtml(String html) {
		if (html == null || html.isBlank()) {
			return "";
		}
		Document documento = Jsoup.parse(html);
		documento.select("p").append("\n");
		documento.select("li").prepend("\n- ").append("\n");

		return documento.body().wholeText().replace('\u00A0', ' ').replaceAll("[\\t\\x0B\\f\\r]+", " ")
				.replaceAll(" *\\n *", "\n").replaceAll("\\n{3,}", "\n\n").trim();
	}

	private void agregarRequisito(OfertaAnalisisDTO resultado, String descripcion, String categoria, String condicion,
			String grupoEquivalencia) {

		if (descripcion == null || descripcion.isBlank()) {
			return;
		}

		RequisitoAnalisisDTO requisito = new RequisitoAnalisisDTO();

		requisito.setCategoria(categoria);
		requisito.setDescripcion(descripcion);
		requisito.setGrupoEquivalencia(grupoEquivalencia);

		List<RequisitoAnalisisDTO> listaCategorizada;
		List<String> listaSimple;

		if ("DESEABLE".equals(condicion)) {
			listaCategorizada = resultado.getRequisitosDeseablesCategorizados();
			listaSimple = resultado.getRequisitosDeseables();
		} else {
			listaCategorizada = resultado.getRequisitosObligatoriosCategorizados();
			listaSimple = resultado.getRequisitosObligatorios();
		}

		boolean repetido = listaCategorizada.stream().anyMatch(r -> r.getCategoria().equals(categoria)
				&& normalizar(r.getDescripcion()).equals(normalizar(descripcion)));

		if (repetido) {
			return;
		}

		listaCategorizada.add(requisito);
		listaSimple.add(descripcion);

		switch (categoria) {
		case "EXPERIENCIA":
			resultado.getExperienciaRequerida().add(descripcion);
			break;

		case "HABILIDADES":
			resultado.getHabilidadesRequeridas().add(descripcion);
			break;

		case "FORMACION":
			resultado.getFormacionRequerida().add(descripcion);
			break;
		}
	}

	private String limpiarRequisito(String texto) {

		return texto.replaceFirst("^[•\\-–*]+\\s*", "").trim();
	}

	private String normalizar(String texto) {

		return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
	}
}
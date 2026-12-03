package com.betacom.jpa.attivita;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.betacom.jpa.dto.input.AttivitaReq;
import com.betacom.jpa.dto.output.AttivitaDTO;
import com.jayway.jsonpath.JsonPath;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AttivitaControllerTest {

	@Autowired
	private MockMvc mockMvc;
	
	@Autowired
	private ObjectMapper objectMapper;
	
	static Integer yogaID;
	
	@Test
	@Order(1)
	public void createAttivita() throws Exception {
		log.debug("createAttivita");
		AttivitaReq req = new AttivitaReq();
		req.setDescrizione("yoga");
		req.setPrezzo(50L);

		mockMvc.perform(post("/rest/attivita/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());
	}
	
	@Test
	@Order(2)
	public void listAttivita() throws Exception {
		log.debug("listAttivita");
		MvcResult result = mockMvc.perform(get("/rest/attivita/list"))
				.andExpect(status().isOk())
				.andReturn();

		String json = result.getResponse().getContentAsString();
		List<AttivitaDTO> lA = objectMapper.readValue(
				json,
				new TypeReference<List<AttivitaDTO>>() {});

		assertFalse(lA.isEmpty());

		AttivitaDTO yoga = lA.stream()
				.filter(a -> "YOGA".equals(a.getDescrizione()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Attività YOGA non trovata"));

		yogaID = yoga.getId();
		
		Assertions.assertThat(yoga.getPrezzo()).isEqualTo(50L);
		lA.forEach(a -> log.debug(a.toString()));
	}
	
	@Test
	@Order(3)
	public void updateAttivita() throws Exception {
		log.debug("updateAttivita");
		AttivitaReq req = new AttivitaReq();
		req.setId(yogaID);  
		req.setPrezzo(80L);

		mockMvc.perform(patch("/rest/attivita/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		// verifico che la modifica abbia avuto effetto
		MvcResult result = mockMvc.perform(get("/rest/attivita/list"))
				.andExpect(status().isOk())
				.andReturn();
		List<AttivitaDTO> lA = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<AttivitaDTO>>() {});

		AttivitaDTO yoga = lA.stream()
				.filter(a -> a.getId().equals(yogaID))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Attività con id 1 non trovata"));

		Assertions.assertThat(yoga.getPrezzo()).isEqualTo(80L);
	}
	
	@Test
	@Order(4)
	public void createAttivitaDuplicateError() throws Exception {
		log.debug("createAttivitaDuplicateError");
		AttivitaReq req = new AttivitaReq();
		req.setDescrizione("YOGA");   // già presente in DB, in MAIUSCOLO
		req.setPrezzo(50L);

		MvcResult result = mockMvc.perform(post("/rest/attivita/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
	}
	
	@Test
	@Order(5)
	public void createAttivitaValidationError() throws Exception {
		log.debug("createAttivitaValidationError");
		AttivitaReq req = new AttivitaReq();
		// niente descrizione, niente prezzo: viola la validation del gruppo Create

		MvcResult result = mockMvc.perform(post("/rest/attivita/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		
		String msg = JsonPath.read(
				result.getResponse().getContentAsString(),
				"$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(6)
	public void deleteAttivitaError() throws Exception {
		log.debug("deleteAttivitaError");
		MvcResult result = mockMvc.perform(delete("/rest/attivita/delete/{id}", 99))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		
		String msg = JsonPath.read(
				result.getResponse().getContentAsString(),
				"$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(7)
	public void deleteAttivita() throws Exception {
		log.debug("deleteAttivita");
		mockMvc.perform(delete("/rest/attivita/delete/{id}", yogaID))
			.andExpect(status().isOk());
	}
	
	@Test
	@Order(8)
	public void updateAttivitaNotFoundError() throws Exception {
		log.debug("updateAttivitaNotFoundError");
		AttivitaReq req = new AttivitaReq();
		req.setId(9999);      // id inesistente
		req.setPrezzo(10L);

		MvcResult result = mockMvc.perform(patch("/rest/attivita/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(9)
	public void updateAttivitaDescrizione() throws Exception {
		log.debug("updateAttivitaDescrizione");
		Integer id = createAttivita("pilates", 40L);   // in DB diventa "PILATES"

		AttivitaReq req = new AttivitaReq();
		req.setId(id);
		req.setDescrizione("PILATES AVANZATO");   // nuova descrizione, non ancora presente

		mockMvc.perform(patch("/rest/attivita/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		// verifico che la descrizione sia cambiata
		MvcResult result = mockMvc.perform(get("/rest/attivita/list"))
				.andExpect(status().isOk())
				.andReturn();
		List<AttivitaDTO> lA = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<AttivitaDTO>>() {});
		AttivitaDTO att = lA.stream()
				.filter(a -> a.getId().equals(id))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Attività non trovata"));
		Assertions.assertThat(att.getDescrizione()).isEqualTo("PILATES AVANZATO");
	}
	
	@Test
	@Order(10)
	public void updateAttivitaDescrizioneDuplicateError() throws Exception {
		log.debug("updateAttivitaDescrizioneDuplicateError");
		createAttivita("boxe", 30L);                        // in DB "BOXE"
		Integer idDaRinominare = createAttivita("kickboxing", 30L);  // in DB "KICKBOXING"

		AttivitaReq req = new AttivitaReq();
		req.setId(idDaRinominare);
		req.setDescrizione("BOXE");   // provo a rinominare KICKBOXING -> BOXE (già esistente)

		MvcResult result = mockMvc.perform(patch("/rest/attivita/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	// helper: crea un'attività via REST e ne restituisce l'id generato
		private Integer createAttivita(String descrizione, Long prezzo) throws Exception {
			AttivitaReq req = new AttivitaReq();
			req.setDescrizione(descrizione);
			req.setPrezzo(prezzo);
			mockMvc.perform(post("/rest/attivita/create")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(req)))
				.andExpect(status().isOk());

			MvcResult result = mockMvc.perform(get("/rest/attivita/list"))
					.andExpect(status().isOk())
					.andReturn();
			List<AttivitaDTO> lA = objectMapper.readValue(
					result.getResponse().getContentAsString(),
					new TypeReference<List<AttivitaDTO>>() {});
			return lA.stream()
					.filter(a -> descrizione.trim().toUpperCase().equals(a.getDescrizione()))
					.findFirst()
					.orElseThrow(() -> new AssertionError("Attività non creata: " + descrizione))
					.getId();
		}
}

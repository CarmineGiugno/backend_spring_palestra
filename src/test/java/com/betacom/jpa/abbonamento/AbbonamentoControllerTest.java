package com.betacom.jpa.abbonamento;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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

import com.betacom.jpa.dto.input.AbbonamentoReq;
import com.betacom.jpa.dto.input.AttivitaReq;
import com.betacom.jpa.dto.input.SocioReq;
import com.betacom.jpa.dto.output.AbbonamentoDTO;
import com.betacom.jpa.dto.output.AttivitaDTO;
import com.betacom.jpa.services.interfaces.IAbbonamentoServices;
import com.betacom.jpa.services.interfaces.IAttivitaServices;
import com.betacom.jpa.services.interfaces.ISocioServices;
import com.jayway.jsonpath.JsonPath;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AbbonamentoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;
	
	@Autowired
	private ISocioServices socioS;
	
	@Autowired
	private IAttivitaServices attivitaS;
	
	@Autowired
	private IAbbonamentoServices abbonamentoS;
	
	// condivisi tra i metodi ordinati 
	static Integer socioID;
	static Integer abbonamentoID;
	static Integer attivitaID;
	
	@Test
	@Order(1)
	public void createAbbonamento() throws Exception {
		log.debug("createAbbonamento");

		// 1) preparo un socio a cui agganciare l'abbonamento
		SocioReq socioReq = new SocioReq();
		socioReq.setNome("Mario");
		socioReq.setCognome("Abbonato");
		socioReq.setCodiceFiscale("MA-ABB-01");
		socioReq.setEmail("ma@tin.it");
		socioS.create(socioReq);

		// 2) recupero l'id generato (non lo hardcodo: vedi spiegazione)
		socioID = socioS.list(null, null, "Abbonato", null).stream()
				.filter(s -> "MA-ABB-01".equals(s.getCodiceFiscale()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Socio di appoggio non creato"))
				.getId();

		// 3) creo l'abbonamento tramite l'endpoint REST
		AbbonamentoReq req = new AbbonamentoReq();
		req.setDataAbbonamento(LocalDate.of(2026, 1, 15));
		req.setDurataAbbonamento(12);
		req.setSocioID(socioID);

		mockMvc.perform(post("/rest/abbonamento/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());
	}
	
	@Test
	@Order(2)
	public void listBySocio() throws Exception {
		log.debug("listBySocio");
		MvcResult result = mockMvc.perform(
				get("/rest/abbonamento/listBySocio/{socioID}", socioID))
				.andExpect(status().isOk())
				.andReturn();

		List<AbbonamentoDTO> lA = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<AbbonamentoDTO>>() {});

		assertFalse(lA.isEmpty());

		AbbonamentoDTO abb = lA.get(0);
		abbonamentoID = abb.getId();   // lo salvo per update/delete successivi
		Assertions.assertThat(abb.getDurataAbbonamento()).isEqualTo(12);
		lA.forEach(a -> log.debug(a.toString()));
	}
	
	@Test
	@Order(3)
	public void updateAbbonamento() throws Exception {
		log.debug("updateAbbonamento");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(abbonamentoID);
		req.setSocioID(socioID);
		req.setDurataAbbonamento(24);

		mockMvc.perform(patch("/rest/abbonamento/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		// verifico l'effetto
		MvcResult result = mockMvc.perform(
				get("/rest/abbonamento/listBySocio/{socioID}", socioID))
				.andExpect(status().isOk())
				.andReturn();
		List<AbbonamentoDTO> lA = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<AbbonamentoDTO>>() {});
		AbbonamentoDTO abb = lA.stream()
				.filter(a -> a.getId().equals(abbonamentoID))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Abbonamento non trovato"));
		Assertions.assertThat(abb.getDurataAbbonamento()).isEqualTo(24);
	}
	
	@Test
	@Order(4)
	public void createAbbonamentoSocioError() throws Exception {
		log.debug("createAbbonamentoSocioError");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setDataAbbonamento(LocalDate.of(2026, 1, 15));
		req.setSocioID(9999);   // socio inesistente

		MvcResult result = mockMvc.perform(post("/rest/abbonamento/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(5)
	public void updateAbbonamentoNotOwnedError() throws Exception {
		log.debug("updateAbbonamentoNotOwnedError");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(9999);        // abbonamento inesistente per questo socio
		req.setSocioID(socioID);
		req.setDurataAbbonamento(6);

		MvcResult result = mockMvc.perform(patch("/rest/abbonamento/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(6)
	public void createAbbonamentoValidationError() throws Exception {
		log.debug("createAbbonamentoValidationError");
		AbbonamentoReq req = new AbbonamentoReq();
		// niente dataAbbonamento, niente socioID: viola la validation del gruppo Create

		MvcResult result = mockMvc.perform(post("/rest/abbonamento/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(7)
	public void createAbbonamentoAttivita() throws Exception {
		log.debug("createAbbonamentoAttivita");

		// setup: creo un'attività di appoggio e ne recupero l'id
		AttivitaReq attReq = new AttivitaReq();
		attReq.setDescrizione("spinning");
		attReq.setPrezzo(30L);
		attivitaS.create(attReq);
		attivitaID = attivitaS.list().stream()
				.filter(a -> "SPINNING".equals(a.getDescrizione()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Attività di appoggio non creata"))
				.getId();

		// collego l'attività all'abbonamento
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(abbonamentoID);
		req.setAttivitaID(attivitaID);

		mockMvc.perform(post("/rest/abbonamento/createAbbonamentoAttivita")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		// verifico che l'abbonamento ora contenga l'attività
		List<AttivitaDTO> attivita = getAbbonamento(abbonamentoID).getAttivita();
		Assertions.assertThat(attivita)
				.extracting(AttivitaDTO::getDescrizione)
				.contains("SPINNING");
	}
	
	@Test
	@Order(8)
	public void createAbbonamentoAttivitaDuplicateError() throws Exception {
		log.debug("createAbbonamentoAttivitaDuplicateError");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(abbonamentoID);
		req.setAttivitaID(attivitaID);   // già collegata al test 7

		MvcResult result = mockMvc.perform(post("/rest/abbonamento/createAbbonamentoAttivita")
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
	public void deleteAttivitaWithAbbonamentoError() throws Exception {
		log.debug("deleteAttivitaWithAbbonamentoError");
		MvcResult result = mockMvc.perform(delete("/rest/attivita/delete/{id}", attivitaID))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(10)
	public void deleteAbbonamentoAttivita() throws Exception {
		log.debug("deleteAbbonamentoAttivita");
		mockMvc.perform(delete("/rest/abbonamento/deleteAbbonamentoAttivita/{abboID}/{attivitaID}",
				abbonamentoID, attivitaID))
			.andExpect(status().isOk());

		// verifico che l'attività non sia più collegata
		List<AttivitaDTO> attivita = getAbbonamento(abbonamentoID).getAttivita();
		Assertions.assertThat(attivita)
				.extracting(AttivitaDTO::getDescrizione)
				.doesNotContain("SPINNING");
	}
	
	@Test
	@Order(11)
	public void deleteAbbonamento() throws Exception {
		log.debug("deleteAbbonamento");
		mockMvc.perform(delete("/rest/abbonamento/delete/{abboID}/{socioID}", abbonamentoID, socioID))
				.andExpect(status().isOk());
	}
	
	@Test
	@Order(12)
	public void updateAbbonamentoSocioError() throws Exception {
		log.debug("updateAbbonamentoSocioError");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(9999);
		req.setSocioID(9999);   // socio inesistente
		req.setDurataAbbonamento(6);

		MvcResult result = mockMvc.perform(patch("/rest/abbonamento/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(13)
	public void listBySocioError() throws Exception {
		log.debug("listBySocioError");
		MvcResult result = mockMvc.perform(
				get("/rest/abbonamento/listBySocio/{socioID}", 9999))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.msg").exists())
				.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(14)
	public void deleteAbbonamentoSocioError() throws Exception {
		log.debug("deleteAbbonamentoSocioError");
		MvcResult result = mockMvc.perform(
				delete("/rest/abbonamento/delete/{abboID}/{socioID}", 9999, 9999))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.msg").exists())
				.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(15)
	public void deleteAbbonamentoNotOwnedError() throws Exception {
		log.debug("deleteAbbonamentoNotOwnedError");
		MvcResult result = mockMvc.perform(
				delete("/rest/abbonamento/delete/{abboID}/{socioID}", 9999, socioID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.msg").exists())
				.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}

	@Test
	@Order(16)
	public void createAbbonamentoAttivitaAbbNotFoundError() throws Exception {
		log.debug("createAbbonamentoAttivitaAbbNotFoundError");
		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(9999);          // abbonamento inesistente
		req.setAttivitaID(9999);  // non conta: l'errore scatta prima

		MvcResult result = mockMvc.perform(post("/rest/abbonamento/createAbbonamentoAttivita")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}

	@Test
	@Order(17)
	public void createAbbonamentoAttivitaAttNotFoundError() throws Exception {
		log.debug("createAbbonamentoAttivitaAttNotFoundError");
		Integer abboID = creaAbbonamento(LocalDate.of(2030, 6, 6));   // abbonamento valido

		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(abboID);
		req.setAttivitaID(9999);   // attività inesistente

		MvcResult result = mockMvc.perform(post("/rest/abbonamento/createAbbonamentoAttivita")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}

	@Test
	@Order(18)
	public void deleteAbbonamentoAttivitaAbbNotFoundError() throws Exception {
		log.debug("deleteAbbonamentoAttivitaAbbNotFoundError");
		MvcResult result = mockMvc.perform(delete(
				"/rest/abbonamento/deleteAbbonamentoAttivita/{abboID}/{attivitaID}", 9999, 9999))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(19)
	public void createAbbonamentoDefaultDurata() throws Exception {
		log.debug("createAbbonamentoDefaultDurata");
		LocalDate data = LocalDate.of(2031, 2, 2);
		AbbonamentoReq req = new AbbonamentoReq();
		req.setDataAbbonamento(data);
		// niente durata: il service deve applicare il default 6
		req.setSocioID(socioID);

		mockMvc.perform(post("/rest/abbonamento/create")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		AbbonamentoDTO abb = abbonamentoS.listBySocio(socioID).stream()
				.filter(a -> data.equals(a.getDataAbbonamento()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Abbonamento non trovato"));
		Assertions.assertThat(abb.getDurataAbbonamento()).isEqualTo(6);
	}

	@Test
	@Order(20)
	public void updateAbbonamentoData() throws Exception {
		log.debug("updateAbbonamentoData");
		Integer abboID = creaAbbonamento(LocalDate.of(2032, 3, 3));   // durata 12, data iniziale

		AbbonamentoReq req = new AbbonamentoReq();
		req.setId(abboID);
		req.setSocioID(socioID);
		req.setDataAbbonamento(LocalDate.of(2033, 4, 4));   // cambio SOLO la data

		mockMvc.perform(patch("/rest/abbonamento/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		AbbonamentoDTO abb = abbonamentoS.listBySocio(socioID).stream()
				.filter(a -> a.getId().equals(abboID))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Abbonamento non trovato"));
		Assertions.assertThat(abb.getDataAbbonamento()).isEqualTo(LocalDate.of(2033, 4, 4));
	}
	
	
	// helper: recupera un abbonamento del socio di appoggio tramite l'endpoint
	// listBySocio
	private AbbonamentoDTO getAbbonamento(Integer abboID) throws Exception {
		MvcResult result = mockMvc.perform(get("/rest/abbonamento/listBySocio/{socioID}", socioID))
				.andExpect(status().isOk()).andReturn();
		List<AbbonamentoDTO> lA = objectMapper.readValue(result.getResponse().getContentAsString(),
				new TypeReference<List<AbbonamentoDTO>>() {
				});
		return lA.stream().filter(a -> a.getId().equals(abboID)).findFirst()
				.orElseThrow(() -> new AssertionError("Abbonamento non trovato"));
	}
	
	// helper: crea un abbonamento per socioID con una data distintiva e ne
	// restituisce l'id
	private Integer creaAbbonamento(LocalDate data) throws Exception {
		AbbonamentoReq req = new AbbonamentoReq();
		req.setDataAbbonamento(data);
		req.setDurataAbbonamento(12);
		req.setSocioID(socioID);
		abbonamentoS.create(req);
		return abbonamentoS.listBySocio(socioID).stream().filter(a -> data.equals(a.getDataAbbonamento())).findFirst()
				.orElseThrow(() -> new AssertionError("Abbonamento non creato")).getId();
	}
		
		
		
	
}

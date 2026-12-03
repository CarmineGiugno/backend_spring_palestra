package com.betacom.jpa.socio;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.betacom.jpa.dto.output.SocioDTO;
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
public class SocioListControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ISocioServices socioS;

	@Autowired
	private IAbbonamentoServices abbonamentoS;

	@Autowired
	private IAttivitaServices attivitaS;

	@Test
	@Order(1)
	public void listByCognome() throws Exception {
		log.debug("listByCognome");

		// setup: due soci con cognome che parte per "Ztest" (prefisso raro, per isolare)
		creaSocio("Mario", "Ztestuno", "ZT-1", "zt1@tin.it");
		creaSocio("Luca", "Ztestdue", "ZT-2", "zt2@tin.it");

		MvcResult result = mockMvc.perform(get("/rest/socio/listByCognome")
				.param("cognome", "Ztest"))
				.andExpect(status().isOk())
				.andReturn();

		List<SocioDTO> lS = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<SocioDTO>>() {});

		// contiene entrambi i soci creati...
		Assertions.assertThat(lS).extracting(SocioDTO::getCodiceFiscale)
				.contains("ZT-1", "ZT-2");
		// ...e ogni risultato ha davvero il cognome che inizia per "Ztest" (semantica startingWith)
		Assertions.assertThat(lS).extracting(SocioDTO::getCognome)
				.allMatch(c -> c.startsWith("Ztest"));
	}

	@Test
	@Order(2)
	public void listByAttivita() throws Exception {
		log.debug("listByAttivita");

		// 1) socio
		Integer socioID = creaSocio("Anna", "Zattsocio", "ZATT-1", "zatt@tin.it");

		// 2) attività
		AttivitaReq attReq = new AttivitaReq();
		attReq.setDescrizione("zumba");
		attReq.setPrezzo(20L);
		attivitaS.create(attReq);
		Integer attivitaID = attivitaS.list().stream()
				.filter(a -> "ZUMBA".equals(a.getDescrizione()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Attività ZUMBA non creata"))
				.getId();

		// 3) abbonamento per quel socio
		AbbonamentoReq abbReq = new AbbonamentoReq();
		abbReq.setDataAbbonamento(LocalDate.of(2026, 3, 1));
		abbReq.setDurataAbbonamento(12);
		abbReq.setSocioID(socioID);
		abbonamentoS.create(abbReq);
		Integer abbonamentoID = abbonamentoS.listBySocio(socioID).get(0).getId();

		// 4) collego l'attività all'abbonamento (così il join socio->abb->att esiste)
		AbbonamentoReq linkReq = new AbbonamentoReq();
		linkReq.setId(abbonamentoID);
		linkReq.setAttivitaID(attivitaID);
		abbonamentoS.createAbbonamentoAttivita(linkReq);

		// test: i soci collegati a quell'attività devono includere il nostro
		MvcResult result = mockMvc.perform(get("/rest/socio/listByAttivita")
				.param("attivitaID", String.valueOf(attivitaID)))
				.andExpect(status().isOk())
				.andReturn();

		List<SocioDTO> lS = objectMapper.readValue(
				result.getResponse().getContentAsString(),
				new TypeReference<List<SocioDTO>>() {});

		Assertions.assertThat(lS).extracting(SocioDTO::getCodiceFiscale)
				.contains("ZATT-1");
	}
	
	@Test
	@Order(3)
	public void listEmptyError() throws Exception {
		log.debug("listEmptyError");
		MvcResult result = mockMvc.perform(get("/rest/socio/list")
				.param("cognome", "Zzqqxxnomatch"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.msg").exists())
				.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(4)
	public void updateSocioCodiceFiscale() throws Exception {
		log.debug("updateSocioCodiceFiscale");
		Integer id = creaSocio("Elsa", "Zcambiocf", "ZCF-OLD", "zcf@tin.it");

		SocioReq req = new SocioReq();
		req.setId(id);
		req.setCodiceFiscale("ZCF-NEW");   // nuovo, non ancora presente

		mockMvc.perform(patch("/rest/socio/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		SocioDTO soc = socioS.getById(id);
		Assertions.assertThat(soc.getCodiceFiscale()).isEqualTo("ZCF-NEW");
	}
	
	@Test
	@Order(5)
	public void updateSocioCodiceFiscaleDuplicateError() throws Exception {
		log.debug("updateSocioCodiceFiscaleDuplicateError");
		creaSocio("Anna", "Zdupa", "ZDUP-A", "zdupa@tin.it");          // CF bersaglio (esistente)
		Integer idB = creaSocio("Bruno", "Zdupb", "ZDUP-B", "zdupb@tin.it");

		SocioReq req = new SocioReq();
		req.setId(idB);
		req.setCodiceFiscale("ZDUP-A");   // provo a prendere il CF di un altro socio

		MvcResult result = mockMvc.perform(patch("/rest/socio/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();
		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}

	// helper: crea un socio via service e ne restituisce l'id generato
	private Integer creaSocio(String nome, String cognome, String cf, String email) throws Exception {
		SocioReq req = new SocioReq();
		req.setNome(nome);
		req.setCognome(cognome);
		req.setCodiceFiscale(cf);
		req.setEmail(email);
		socioS.create(req);
		return socioS.list(null, null, cognome, null).stream()
				.filter(s -> cf.equals(s.getCodiceFiscale()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Socio non creato: " + cf))
				.getId();
	}
}
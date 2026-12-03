package com.betacom.jpa.certificato;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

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

import com.betacom.jpa.dto.input.CertificatoReq;
import com.betacom.jpa.dto.input.SocioReq;
import com.betacom.jpa.dto.output.SocioDTO;
import com.betacom.jpa.services.interfaces.ISocioServices;
import com.jayway.jsonpath.JsonPath;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CertificatoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ISocioServices socioS;

	static Integer socioID;
	
	@Test
	@Order(1)
	public void createCertificato() throws Exception {
		log.debug("createCertificato");

		// setup: socio di appoggio, senza certificato
		SocioReq socioReq = new SocioReq();
		socioReq.setNome("Luca");
		socioReq.setCognome("Certificato");
		socioReq.setCodiceFiscale("LC-CERT-01");
		socioReq.setEmail("lc@tin.it");
		socioS.create(socioReq);
		socioID = socioS.list(null, null, "Certificato", null).stream()
				.filter(s -> "LC-CERT-01".equals(s.getCodiceFiscale()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Socio di appoggio non creato"))
				.getId();

		// primo inserimento del certificato
		CertificatoReq req = new CertificatoReq();
		req.setSocioID(socioID);
		req.setDataCertificato(LocalDate.of(2026, 9, 15));
		req.setTipo(true);   // agonistico

		mockMvc.perform(put("/rest/certificato/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		SocioDTO soc = getSocio(socioID);
		Assertions.assertThat(soc.getCertificato()).isNotNull();
		Assertions.assertThat(soc.getCertificato().getTipo()).isEqualTo("agonistico");
		Assertions.assertThat(soc.getCertificato().getDataCertificato())
				.isEqualTo(LocalDate.of(2026, 9, 15));
	}
	
	@Test
	@Order(2)
	public void updateCertificato() throws Exception {
		log.debug("updateCertificato");

		// stesso socio: ora il certificato esiste già, quindi viene aggiornato
		CertificatoReq req = new CertificatoReq();
		req.setSocioID(socioID);
		req.setDataCertificato(LocalDate.of(2027, 1, 10));
		req.setTipo(false);   // normale

		mockMvc.perform(put("/rest/certificato/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		SocioDTO soc = getSocio(socioID);
		Assertions.assertThat(soc.getCertificato().getTipo()).isEqualTo("normale");
		Assertions.assertThat(soc.getCertificato().getDataCertificato())
				.isEqualTo(LocalDate.of(2027, 1, 10));
	}
	
	@Test
	@Order(3)
	public void updateCertificatoSocioError() throws Exception {
		log.debug("updateCertificatoSocioError");
		CertificatoReq req = new CertificatoReq();
		req.setSocioID(9999);   // socio inesistente
		req.setDataCertificato(LocalDate.of(2026, 9, 15));

		MvcResult result = mockMvc.perform(put("/rest/certificato/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.msg").exists())
			.andReturn();

		String msg = JsonPath.read(result.getResponse().getContentAsString(), "$.msg");
		log.debug("error {}", msg);
	}
	
	@Test
	@Order(4)
	public void updateCertificatoValidationError() throws Exception {
		log.debug("updateCertificatoValidationError");
		CertificatoReq req = new CertificatoReq();
		// niente dataCertificato, niente socioID: viola la validation del gruppo Create

		MvcResult result = mockMvc.perform(put("/rest/certificato/update")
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
	public void updateCertificatoTipoNull() throws Exception {
		log.debug("updateCertificatoTipoNull");
		CertificatoReq req = new CertificatoReq();
		req.setSocioID(socioID);
		req.setDataCertificato(LocalDate.of(2028, 5, 5));
		// niente tipo: il service deve applicare il default false ("normale")

		mockMvc.perform(put("/rest/certificato/update")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(req)))
			.andExpect(status().isOk());

		SocioDTO soc = getSocio(socioID);
		Assertions.assertThat(soc.getCertificato().getTipo()).isEqualTo("normale");
		Assertions.assertThat(soc.getCertificato().getDataCertificato())
				.isEqualTo(LocalDate.of(2028, 5, 5));
	}
	
	// helper: recupera un socio tramite l'endpoint getById
		private SocioDTO getSocio(Integer id) throws Exception {
			MvcResult result = mockMvc.perform(get("/rest/socio/getById")
					.param("id", String.valueOf(id)))
					.andExpect(status().isOk())
					.andReturn();
			return objectMapper.readValue(
					result.getResponse().getContentAsString(), SocioDTO.class);
		}
}

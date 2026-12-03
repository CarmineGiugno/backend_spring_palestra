package com.betacom.jpa.process;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RequiredArgsConstructor
@Slf4j
@Component
public class ProcessJPA {

//	private final ISocioServices socioS;
//	private final ICertificatoServices certifS;
//	
//	public void createSocio()  {
//		
//		log.debug("Create Socio....");
//		try {
//			socioS.create(SocioReq.builder()
//					.nome("Paolo")
//					.cognome("Verde")
//					.codiceFiscale("111111")
//					.email("v@tin.it")
//					.build());	
//			
//			socioS.create(SocioReq.builder()
//					.nome("Anna")
//					.cognome("Bianca")
//					.codiceFiscale("22222")
//					.email("b@tin.it")
//					.build());
//			
//			socioS.create(SocioReq.builder()
//					.nome("Giuseppe")
//					.cognome("Nero")
//					.codiceFiscale("33333")
//					.email("n@tin.it")
//					.build());
//			
//		} catch (Exception e) {
//			log.error(e.getMessage());
//		}
//	}
//	
//	public void listSocio() {
//		try {
//			List<SocioDTO> ls = socioS.list();
//			ls.forEach(s -> log.debug(s.toString()));
//		}catch (Exception e) {
//			log.error(e.getMessage());
//		}
//	}
//	
//	public void setCertificato() {
//		try {
//			certifS.updateCertificato(CertificatoReq.builder()
//					.dataCertificato(LocalDate.parse("2026-09-15"))
//					.tipo(true)
//					.socioID(1)
//					.build());
//		} catch (Exception e) {
//			log.error("Errore in aggiornamento certificato {}", e.getMessage());
//		}
//	}
//	
//	public void updateSocio() {
//		try {
//			socioS.update(SocioReq.builder()
//					.id(1)
//					.nome("Alice")
//					.codiceFiscale("2222MOD")
//					.build()
//					);
//		} catch (Exception e) {
//			log.error("Errore in aggiornamento socio {}", e.getMessage());
//		}
//	}
//	
//	public void deleteSocio() {
//		try {
//			socioS.delete(1);
//		} catch (Exception e) {
//			log.error("Errore in delete socio {}", e.getMessage());
//		}
//	}
}

package com.betacom.jpa.services.implementations;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.betacom.jpa.dto.input.AttivitaReq;
import com.betacom.jpa.dto.output.AttivitaDTO;
import com.betacom.jpa.exceptions.AcademyException;
import com.betacom.jpa.mapper.AttivitaMap;
import com.betacom.jpa.models.Attivita;
import com.betacom.jpa.repositories.IAbbonamentoRepository;
import com.betacom.jpa.repositories.IAttivitaRepository;
import com.betacom.jpa.services.interfaces.IAttivitaServices;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class AttivitaImpl implements IAttivitaServices{

	private final IAttivitaRepository attivitaR;
	private final IAbbonamentoRepository abbonamentoR;
	
	
	public static final Set<String> VALORI_PREDEFINITI = Set.of(
			"yoga", "crossfit", "boxe", "cardio");
	
	@Transactional
	@Override
	public void create(AttivitaReq req) throws Exception {
		 //se la descrizione è già presente segnalare errore
		log.debug("create()", req);
		
		if(attivitaR.existsByDescrizione(req.getDescrizione()))
			throw new AcademyException("descr-fnd");
		
		Attivita att = new Attivita();
		att.setDescrizione(req.getDescrizione().trim().toUpperCase());
		att.setPrezzo(req.getPrezzo());
		attivitaR.save(att);
	}

	@Transactional
	@Override
	public void update(AttivitaReq req) throws Exception {
		log.debug("update()", req);
		Attivita att = attivitaR.findById(req.getId())
				.orElseThrow(() -> new AcademyException("abbo-attiv-ntfnd"));
		if(req.getDescrizione() != null && !req.getDescrizione().equalsIgnoreCase(att.getDescrizione())) {
			if(attivitaR.existsByDescrizione(req.getDescrizione()))
			throw new AcademyException("descr-fnd");
		att.setDescrizione(req.getDescrizione().trim().toUpperCase());
		}
		
		if(req.getPrezzo() != null) att.setPrezzo(req.getPrezzo());
		attivitaR.save(att);
		
	}

	@Override
	public void delete(Integer id) throws Exception {
		log.debug("delete {}", id);
		Attivita att = attivitaR.findById(id)
				.orElseThrow(() -> new AcademyException("abbo-attiv-ntfnd"));
		if(!att.getAbbonamento().isEmpty())
			throw new AcademyException("abb-pres");
		attivitaR.delete(att);
	}
	
	@Override
	public List<AttivitaDTO> list() throws Exception {
		List<Attivita> ls = attivitaR.findAll();
		return AttivitaMap.buildAttivitaDTO(ls);
	}
}

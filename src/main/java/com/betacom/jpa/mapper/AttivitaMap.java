package com.betacom.jpa.mapper;

import java.util.List;

import com.betacom.jpa.dto.output.AttivitaDTO;
import com.betacom.jpa.models.Attivita;

public class AttivitaMap {

	public static AttivitaDTO buildAttivitaDTO(Attivita s) {
		return AttivitaDTO.builder()
				.id(s.getId())
				.descrizione(s.getDescrizione())
				.prezzo(s.getPrezzo())
				.build();
	}
	
	public static List<AttivitaDTO> buildAttivitaDTO(List<Attivita> ls){
		return ls.stream()
				.map(s -> buildAttivitaDTO(s))
				.toList();
	}
}

package com.betacom.jpa.dto.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString
public class AttivitaReq {
	
	@NotNull(groups = ValidationGroup.Update.class, message = "att-no-id")
	private Integer id;
	
	@NotNull(groups = ValidationGroup.Create.class, message = "att-no-descr")
	@NotBlank(groups = ValidationGroup.Create.class, message = "att-no-descr")
	private String descrizione;
	
	@NotNull(groups = ValidationGroup.Create.class, message = "att-no-prezzo")
	private Long prezzo;
	//List<Abbonamento> abbonamenti; 
}

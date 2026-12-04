package com.promaty.rrhh.services.annex.business.change;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.promaty.rrhh.dto.annex.UpdateAnnexDto;
import com.promaty.rrhh.entity.Annex;
import com.promaty.rrhh.entity.Contract;
import com.promaty.rrhh.entity.ContractType;
import com.promaty.rrhh.entity.Staff;
import com.promaty.rrhh.repository.ContractTypeRepository;
import com.promaty.rrhh.services.contract.business.StaffContractPeriodPolicy;

@ExtendWith(MockitoExtension.class)
class ConversionToIndefiniteRuleTest {

	private static final Long STAFF_ID = 9L;
	private static final Long CONTRACT_ID = 1L;
	private static final LocalDate INICIO = LocalDate.of(2026, 7, 1);

	@Mock
	private ContractTypeRepository contractTypeRepository;
	@Mock
	private StaffContractPeriodPolicy contractPeriodPolicy;

	@InjectMocks
	private ConversionToIndefiniteRule rule;

	@Test
	void validate_contratoYaIndefinido_rechazaElTipoDeAnexo() {
		Map<String, String> errores = new LinkedHashMap<>();

		rule.validate(new UpdateAnnexDto(), contratoDe(tipo("I"), null), errores);

		assertThat(errores).containsEntry("annexTypeId", "El contrato ya es indefinido.");
	}

	@Test
	void validate_contratoPorObraOFaena_noAgregaErrores() {
		Map<String, String> errores = new LinkedHashMap<>();

		rule.validate(new UpdateAnnexDto(), contratoDe(tipo("O"), null), errores);

		assertThat(errores).isEmpty();
	}

	@Test
	void validate_openPeriodCollidesWithFutureContract_rejectsAnnexType() {
		when(contractPeriodPolicy.findConflict(STAFF_ID, INICIO, null, CONTRACT_ID))
			.thenReturn(Optional.of(StaffContractPeriodPolicy.OVERLAP_MESSAGE));
		Map<String, String> errores = new LinkedHashMap<>();

		rule.validate(new UpdateAnnexDto(), contratoDe(tipo("F"), LocalDate.of(2026, 12, 31)), errores);

		assertThat(errores).containsEntry("annexTypeId", StaffContractPeriodPolicy.OVERLAP_MESSAGE);
	}

	@Test
	void apply_pasaElContratoAIndefinidoSinFechaDeTerminoYGuardaLoAnterior() {
		ContractType plazoFijo = tipo("F");
		ContractType indefinido = tipo("I");
		Contract contract = contratoDe(plazoFijo, LocalDate.of(2026, 12, 31));
		when(contractTypeRepository.findByCode("I")).thenReturn(Optional.of(indefinido));
		Annex annex = new Annex();

		rule.apply(annex, contract);

		assertThat(contract.getContractType()).isEqualTo(indefinido);
		assertThat(contract.getEndDate()).isNull();
		assertThat(annex.getPreviousContractType()).isEqualTo(plazoFijo);
		assertThat(annex.getPreviousEndDate()).isEqualTo(LocalDate.of(2026, 12, 31));
	}

	private ContractType tipo(String code) {
		ContractType type = new ContractType();
		type.setCode(code);
		return type;
	}

	private Contract contratoDe(ContractType type, LocalDate endDate) {
		Staff staff = new Staff();
		staff.setId(STAFF_ID);
		Contract contract = new Contract();
		contract.setId(CONTRACT_ID);
		contract.setStaff(staff);
		contract.setContractType(type);
		contract.setStartDate(INICIO);
		contract.setEndDate(endDate);
		return contract;
	}
}

package com.promaty.rrhh.controller.file;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.promaty.rrhh.config.SecurityConfig;
import com.promaty.rrhh.dto.file.FileDownload;
import com.promaty.rrhh.exception.ResourceNotFoundException;
import com.promaty.rrhh.services.file.FileService;
import com.promaty.rrhh.support.TestJwt;

@WebMvcTest(FileController.class)
@Import(SecurityConfig.class)
@EnableWebSecurity
@TestPropertySource(properties = "jwt.secret=" + TestJwt.SECRET)
class FileControllerTest {

	private static final String AUTENTICADO = TestJwt.bearer();
	private static final byte[] CONTENIDO = {1, 2, 3};

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FileService fileService;

	@Test
	void download_autenticadoConAcceso_retorna200ConElArchivo() throws Exception {
		when(fileService.download("3f2c"))
			.thenReturn(new FileDownload(new ByteArrayResource(CONTENIDO), "cedula.pdf", "application/pdf"));

		mockMvc.perform(get("/files/3f2c").header(HttpHeaders.AUTHORIZATION, AUTENTICADO))
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cedula.pdf\""))
			.andExpect(content().contentType("application/pdf"))
			.andExpect(content().bytes(CONTENIDO));
	}

	@Test
	void download_nombreConCaracteresPeligrosos_quedaSaneadoEnLaCabecera() throws Exception {
		when(fileService.download("3f2c"))
			.thenReturn(new FileDownload(new ByteArrayResource(CONTENIDO), "a\"b\r\nX-Inyectado: 1.pdf", "application/pdf"));

		mockMvc.perform(get("/files/3f2c").header(HttpHeaders.AUTHORIZATION, AUTENTICADO))
			.andExpect(status().isOk())
			.andExpect(header().doesNotExist("X-Inyectado"));
	}

	@Test
	void download_sinAcceso_retorna404ConErrorEstandar() throws Exception {
		when(fileService.download("3f2c")).thenThrow(new ResourceNotFoundException("Archivo no encontrado"));

		mockMvc.perform(get("/files/3f2c").header(HttpHeaders.AUTHORIZATION, AUTENTICADO))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.error.message").value("Archivo no encontrado"));
	}

	@Test
	void download_sinToken_retorna401() throws Exception {
		mockMvc.perform(get("/files/3f2c"))
			.andExpect(status().isUnauthorized());
	}
}

package com.promaty.rrhh.services.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import com.promaty.rrhh.dto.file.FileDownload;
import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.UploadedFile;
import com.promaty.rrhh.exception.ResourceNotFoundException;
import com.promaty.rrhh.repository.UploadedFileRepository;
import com.promaty.rrhh.services.shared.FileStorageService;
import com.promaty.rrhh.services.shared.attachment.FileAccessPolicy;

@ExtendWith(MockitoExtension.class)
class FileServiceImplTest {

	private static final String MEDIA_FILE_ID = "3f2c";
	private static final String STORAGE_PATH = "CONTRACT/5/abc.pdf";
	private static final Long ENTITY_ID = 5L;

	@Mock
	private UploadedFileRepository uploadedFileRepository;

	@Mock
	private FileStorageService fileStorageService;

	@Mock
	private FileAccessPolicy contractPolicy;

	private FileServiceImpl service;

	@BeforeEach
	void setUp() {
		when(contractPolicy.entityType()).thenReturn(AttachmentEntityType.CONTRACT);
		service = new FileServiceImpl(uploadedFileRepository, fileStorageService, List.of(contractPolicy));
	}

	private static UploadedFile fileOf(AttachmentEntityType type) {
		UploadedFile file = new UploadedFile();
		file.setMediaFileId(MEDIA_FILE_ID);
		file.setEntityType(type);
		file.setEntityId(ENTITY_ID);
		file.setFileName("cedula.pdf");
		file.setStoragePath(STORAGE_PATH);
		file.setContentType("application/pdf");
		return file;
	}

	@Test
	void download_archivoInexistente_lanzaNotFound() {
		when(uploadedFileRepository.findByMediaFileId(MEDIA_FILE_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.download(MEDIA_FILE_ID)).isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void download_politicaDeniega_lanzaNotFoundSinLeerElDisco() {
		when(uploadedFileRepository.findByMediaFileId(MEDIA_FILE_ID)).thenReturn(Optional.of(fileOf(AttachmentEntityType.CONTRACT)));
		when(contractPolicy.canDownload(ENTITY_ID)).thenReturn(false);

		assertThatThrownBy(() -> service.download(MEDIA_FILE_ID))
			.isInstanceOf(ResourceNotFoundException.class)
			.hasMessage("Archivo no encontrado");
		verify(fileStorageService, never()).load(STORAGE_PATH);
	}

	@Test
	void download_dominioSinPolitica_deniegaPorDefecto() {
		when(uploadedFileRepository.findByMediaFileId(MEDIA_FILE_ID)).thenReturn(Optional.of(fileOf(AttachmentEntityType.ANNEX)));

		assertThatThrownBy(() -> service.download(MEDIA_FILE_ID)).isInstanceOf(ResourceNotFoundException.class);
		verify(fileStorageService, never()).load(STORAGE_PATH);
	}

	@Test
	void download_politicaPermite_entregaElArchivo() {
		Resource resource = new ByteArrayResource(new byte[] {1});
		when(uploadedFileRepository.findByMediaFileId(MEDIA_FILE_ID)).thenReturn(Optional.of(fileOf(AttachmentEntityType.CONTRACT)));
		when(contractPolicy.canDownload(ENTITY_ID)).thenReturn(true);
		when(fileStorageService.load(STORAGE_PATH)).thenReturn(resource);

		FileDownload result = service.download(MEDIA_FILE_ID);

		assertThat(result.resource()).isSameAs(resource);
		assertThat(result.fileName()).isEqualTo("cedula.pdf");
		assertThat(result.contentType()).isEqualTo("application/pdf");
	}
}

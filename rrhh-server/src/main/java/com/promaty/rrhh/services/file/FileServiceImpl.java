package com.promaty.rrhh.services.file;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.promaty.rrhh.dto.file.FileDownload;
import com.promaty.rrhh.entity.AttachmentEntityType;
import com.promaty.rrhh.entity.UploadedFile;
import com.promaty.rrhh.exception.ResourceNotFoundException;
import com.promaty.rrhh.repository.UploadedFileRepository;
import com.promaty.rrhh.services.shared.FileStorageService;
import com.promaty.rrhh.services.shared.attachment.FileAccessPolicy;

@Service
public class FileServiceImpl implements FileService {

	private static final String FILE_NOT_FOUND_MESSAGE = "Archivo no encontrado";

	private final UploadedFileRepository uploadedFileRepository;
	private final FileStorageService fileStorageService;
	private final Map<AttachmentEntityType, FileAccessPolicy> policiesByType;

	public FileServiceImpl(
		UploadedFileRepository uploadedFileRepository,
		FileStorageService fileStorageService,
		List<FileAccessPolicy> policies
	) {
		this.uploadedFileRepository = uploadedFileRepository;
		this.fileStorageService = fileStorageService;
		this.policiesByType = policies.stream()
			.collect(Collectors.toMap(FileAccessPolicy::entityType, Function.identity()));
	}

	@Override
	@Transactional(readOnly = true)
	public FileDownload download(String mediaFileId) {
		UploadedFile metadata = uploadedFileRepository.findByMediaFileId(mediaFileId)
			.orElseThrow(() -> new ResourceNotFoundException(FILE_NOT_FOUND_MESSAGE));

		if (!canDownload(metadata)) {
			throw new ResourceNotFoundException(FILE_NOT_FOUND_MESSAGE);
		}

		return new FileDownload(
			fileStorageService.load(metadata.getStoragePath()),
			metadata.getFileName(),
			metadata.getContentType()
		);
	}

	private boolean canDownload(UploadedFile metadata) {
		FileAccessPolicy policy = policiesByType.get(metadata.getEntityType());
		return policy != null && policy.canDownload(metadata.getEntityId());
	}
}

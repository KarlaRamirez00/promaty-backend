package com.promaty.rrhh.controller.file;

import java.util.regex.Pattern;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.promaty.rrhh.dto.file.FileDownload;
import com.promaty.rrhh.services.file.FileService;

@RestController
@RequestMapping("/files")
public class FileController {

    private static final Pattern CONTROL_CHARACTERS = Pattern.compile("\\p{Cntrl}");

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @GetMapping("/{mediaFileId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> download(@PathVariable String mediaFileId) {
        FileDownload file = fileService.download(mediaFileId);

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(withoutControlCharacters(file.fileName())).build().toString())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .body(file.resource());
    }

    private static String withoutControlCharacters(String fileName) {
        return CONTROL_CHARACTERS.matcher(fileName).replaceAll("");
    }
}

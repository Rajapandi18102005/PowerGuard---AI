
package com.powerguard.service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.powerguard.entity.Lab;
import com.powerguard.entity.TimetableUpload;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.TimetableUploadRepository;

@Service
public class TimetableUploadService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "jpg", "jpeg", "png",
            "webp", "bmp", "tif", "tiff"
    );

    private final LabRepository labRepository;
    private final TimetableUploadRepository uploadRepository;
    private final RestClient aiRestClient;

    public TimetableUploadService(
            LabRepository labRepository,
            TimetableUploadRepository uploadRepository,
            RestClient aiRestClient) {

        this.labRepository = labRepository;
        this.uploadRepository = uploadRepository;
        this.aiRestClient = aiRestClient;
    }

    public Map<String, Object> uploadTimetable(
            Long labId,
            MultipartFile file) {

        // 1. Validate laboratory.
        if (labId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Laboratory ID is required."
            );
        }

        Optional<Lab> lab = labRepository.findById(labId);

        if (lab.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Laboratory not found."
            );
        }

        // 2. Validate file.
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a timetable file."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size must not exceed 10 MB."
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid filename."
            );
        }

        // 3. Sanitize filename.
        originalFilename = originalFilename.replace('\\', '/');

        originalFilename = originalFilename.substring(
                originalFilename.lastIndexOf('/') + 1
        );

        int dotIndex = originalFilename.lastIndexOf('.');

        if (dotIndex <= 0 ||
                dotIndex == originalFilename.length() - 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File must have a valid extension."
            );
        }

        String extension = originalFilename
                .substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Supported formats: PDF, JPG, JPEG, PNG, WEBP, BMP, TIF and TIFF."
            );
        }

        // 4. Determine content type.
        String contentType = file.getContentType();

        if (contentType == null || contentType.isBlank()) {
            contentType = extension.equals("pdf")
                    ? MediaType.APPLICATION_PDF_VALUE
                    : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        // 5. Save upload metadata.
        TimetableUpload upload = new TimetableUpload(
                labId,
                originalFilename,
                contentType,
                file.getSize()
        );

        upload = uploadRepository.save(upload);

        try {

            // 6. Read file bytes.
            byte[] fileBytes = file.getBytes();

            // 7. Create resource with original filename.
           // 7. Create resource with original filename.
final String uploadFilename = originalFilename;

ByteArrayResource fileResource = new ByteArrayResource(fileBytes) {

    @Override
    public String getFilename() {
        return uploadFilename;
    }
};

            // 8. Build multipart request.
            MultipartBodyBuilder multipartBuilder =
                    new MultipartBodyBuilder();

            multipartBuilder.part("file", fileResource)
                    .filename(uploadFilename)
                    .contentType(MediaType.parseMediaType(contentType));

            MultiValueMap<String, HttpEntity<?>> multipartBody =
                    multipartBuilder.build();

            // 9. Forward file to Python AI service.
            Map<String, Object> aiResponse = aiRestClient.post()
                    .uri("/timetable/extract")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipartBody)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            Map<String, Object>>() {});

            // 10. Validate AI response.
            if (aiResponse == null ||
                    !Boolean.TRUE.equals(aiResponse.get("success"))) {

                throw new IllegalStateException(
                        "AI service did not return a successful extraction."
                );
            }

            Object extractedText = aiResponse.get("extractedText");

            if (extractedText == null ||
                    extractedText.toString().isBlank()) {

                throw new IllegalStateException(
                        "No timetable text could be extracted from the file."
                );
            }

            // 11. Update upload record.
            upload.setExtractedText(extractedText.toString());
            upload.setProcessingStatus("EXTRACTED");

            upload.setProcessingMessage(
                    "Text extraction completed successfully."
            );

            upload = uploadRepository.save(upload);

            // 12. Prepare response.
            Map<String, Object> response = new HashMap<>();

            response.put("success", true);
            response.put("uploadId", upload.getId());
            response.put("labId", upload.getLabId());
            response.put("filename", upload.getOriginalFilename());
            response.put("processingStatus", upload.getProcessingStatus());

            response.put(
                    "extractionMethod",
                    aiResponse.getOrDefault("extractionMethod", "UNKNOWN")
            );

            response.put(
                    "pageCount",
                    aiResponse.getOrDefault("pageCount", 0)
            );

            response.put(
                    "characterCount",
                    aiResponse.getOrDefault("characterCount", 0)
            );

            response.put(
                    "extractedText",
                    upload.getExtractedText()
            );

            response.put(
                    "message",
                    "Timetable uploaded and text extracted successfully."
            );

            return response;

        } catch (IOException |
                 RestClientException |
                 IllegalStateException exception) {

            // 13. Save failure details.
            upload.setProcessingStatus("FAILED");

            upload.setProcessingMessage(
                    exception.getMessage() == null
                            ? "Timetable extraction failed."
                            : exception.getMessage()
            );

            uploadRepository.save(upload);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Timetable extraction failed: "
                            + exception.getMessage()
            );
        }
    }
}

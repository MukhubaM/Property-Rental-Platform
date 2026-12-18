package propertyrental.platform.media.api.controller;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import propertyrental.platform.media.api.dto.request.CreateUnitImageRequest;
import propertyrental.platform.media.api.dto.request.UpdateUnitImageRequest;
import propertyrental.platform.media.api.dto.response.UnitImageResponse;
import propertyrental.platform.media.application.service.UnitImageService;

@RestController
@RequestMapping("/api/v1/rental-units/{rentalUnitId}/images")
@RequiredArgsConstructor
public class UnitImageController {

    private final UnitImageService unitImageService;

    @GetMapping
    public List<UnitImageResponse> getImages(@PathVariable("rentalUnitId") UUID rentalUnitId) {

        return unitImageService.getImages(rentalUnitId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UnitImageResponse addImage(@PathVariable("rentalUnitId")
                                      UUID rentalUnitId,
                                      @Valid @RequestBody
                                      CreateUnitImageRequest request) {

        return unitImageService.addImage(rentalUnitId, request);
    }

    @PutMapping("/{imageId}")
    public UnitImageResponse updateImage(@PathVariable("rentalUnitId")
                                         UUID rentalUnitId,
                                         @PathVariable("imageId")
                                         UUID imageId,
                                         @Valid @RequestBody
                                         UpdateUnitImageRequest request) {

        return unitImageService.updateImage(rentalUnitId, imageId, request);
    }

    @DeleteMapping("/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable("rentalUnitId")
                            UUID rentalUnitId,
                            @PathVariable("imageId")
                            UUID imageId) {

        unitImageService.deleteImage(rentalUnitId, imageId);
    }
}

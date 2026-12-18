package propertyrental.platform.listing.api.controller;

import jakarta.validation.Valid;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

import propertyrental.platform.listing.api.dto.request.CreatePropertyRequest;
import propertyrental.platform.listing.api.dto.response.PropertyResponse;
import propertyrental.platform.listing.application.service.PropertyService;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.listing.api.dto.request.UpdatePropertyRequest;

@RestController
@RequestMapping("/api/v1/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertyService propertyService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PropertyResponse createProperty(@Valid @RequestBody CreatePropertyRequest request) {

        return propertyService.createProperty(request);
    }

    @GetMapping("/{id}")
    public PropertyResponse getProperty(@PathVariable("id") UUID id) {

        return propertyService.getPropertyById(id);
    }

    @GetMapping
    public PageResponse<PropertyResponse> getProperties(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "provinceId", required = false) Long provinceId,
            @RequestParam(name = "cityId", required = false) Long cityId,
            @RequestParam(name = "suburbId", required = false) Long suburbId,
            @RequestParam(name = "propertyTypeId", required = false) Long propertyTypeId,
            @RequestParam(name = "listingStatusId", required = false) Long listingStatusId,
            @RequestParam(name = "ownerId", required = false) UUID ownerId) {

        return propertyService.getProperties(page, size, provinceId, cityId, suburbId,
                propertyTypeId, listingStatusId, ownerId);
    }

    @PutMapping("/{id}")
    public PropertyResponse updateProperty(@PathVariable("id")
                                           UUID id,
                                           @Valid @RequestBody
                                           UpdatePropertyRequest request) {

        return propertyService.updateProperty(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProperty(@PathVariable("id") UUID id) {
        propertyService.deleteProperty(id);
    }
}

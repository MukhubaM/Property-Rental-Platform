package propertyrental.platform.listing.api.controller;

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

import propertyrental.platform.listing.api.dto.request.SetPropertyFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.service.PropertyFacilityService;

@RestController
@RequestMapping("/api/v1/properties/{propertyId}/facilities")
@RequiredArgsConstructor
public class PropertyFacilityController {

    private final PropertyFacilityService propertyFacilityService;

    @GetMapping
    public List<FacilityResponse> getFacilities(@PathVariable("propertyId") UUID propertyId) {

        return propertyFacilityService.getFacilities(propertyId);
    }

    @PutMapping
    public List<FacilityResponse> replaceFacilities(@PathVariable("propertyId")
                                                    UUID propertyId,
                                                    @Valid @RequestBody
                                                    SetPropertyFacilitiesRequest request) {

        return propertyFacilityService.replaceFacilities(propertyId, request);
    }

    @PostMapping("/{facilityId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityResponse addFacility(@PathVariable("propertyId")
                                        UUID propertyId,
                                        @PathVariable("facilityId")
                                        Long facilityId) {

        return propertyFacilityService.addFacility(propertyId, facilityId);
    }

    @DeleteMapping("/{facilityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFacility(@PathVariable("propertyId")
                               UUID propertyId,
                               @PathVariable("facilityId")
                               Long facilityId) {

        propertyFacilityService.removeFacility(propertyId, facilityId);
    }
}

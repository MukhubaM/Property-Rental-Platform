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

import propertyrental.platform.listing.api.dto.request.SetUnitFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.service.UnitFacilityService;

@RestController
@RequestMapping("/api/v1/rental-units/{rentalUnitId}/facilities")
@RequiredArgsConstructor
public class UnitFacilityController {

    private final UnitFacilityService unitFacilityService;

    @GetMapping
    public List<FacilityResponse> getFacilities(@PathVariable("rentalUnitId") UUID rentalUnitId) {

        return unitFacilityService.getFacilities(rentalUnitId);
    }

    @PutMapping
    public List<FacilityResponse> replaceFacilities(@PathVariable("rentalUnitId")
                                                    UUID rentalUnitId,
                                                    @Valid @RequestBody
                                                    SetUnitFacilitiesRequest request) {

        return unitFacilityService.replaceFacilities(rentalUnitId, request);
    }

    @PostMapping("/{facilityId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityResponse addFacility(@PathVariable("rentalUnitId")
                                        UUID rentalUnitId,
                                        @PathVariable("facilityId")
                                        Long facilityId) {

        return unitFacilityService.addFacility(rentalUnitId, facilityId);
    }

    @DeleteMapping("/{facilityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFacility(@PathVariable("rentalUnitId")
                               UUID rentalUnitId,
                               @PathVariable("facilityId")
                               Long facilityId) {

        unitFacilityService.removeFacility(rentalUnitId, facilityId);
    }
}

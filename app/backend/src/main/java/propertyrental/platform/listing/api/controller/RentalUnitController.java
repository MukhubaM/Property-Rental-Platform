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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import propertyrental.platform.listing.api.dto.request.CreateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.request.UpdateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.response.RentalUnitResponse;
import propertyrental.platform.listing.application.service.RentalUnitService;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RentalUnitController {

    private final RentalUnitService rentalUnitService;

    @PostMapping("/properties/{propertyId}/rental-units")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalUnitResponse createRentalUnit(@PathVariable("propertyId")
                                               UUID propertyId,
                                               @Valid @RequestBody
                                               CreateRentalUnitRequest request) {

        return rentalUnitService.createRentalUnit(propertyId, request);
    }

    @GetMapping("/properties/{propertyId}/rental-units")
    public List<RentalUnitResponse> getRentalUnits(
            @PathVariable("propertyId") UUID propertyId,
            @RequestParam(name = "availabilityStatusId", required = false) Long availabilityStatusId,
            @RequestParam(name = "isFurnished", required = false) Boolean isFurnished) {

        return rentalUnitService.getRentalUnits(propertyId, availabilityStatusId, isFurnished);
    }

    @GetMapping("/rental-units/{id}")
    public RentalUnitResponse getRentalUnit(@PathVariable("id") UUID id) {

        return rentalUnitService.getRentalUnitById(id);
    }

    @PutMapping("/rental-units/{id}")
    public RentalUnitResponse updateRentalUnit(@PathVariable("id")
                                               UUID id,
                                               @Valid @RequestBody
                                               UpdateRentalUnitRequest request) {

        return rentalUnitService.updateRentalUnit(id, request);
    }

    @DeleteMapping("/rental-units/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRentalUnit(@PathVariable("id") UUID id) {
        rentalUnitService.deleteRentalUnit(id);
    }
}
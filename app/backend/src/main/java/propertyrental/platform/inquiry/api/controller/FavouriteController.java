package propertyrental.platform.inquiry.api.controller;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import propertyrental.platform.inquiry.api.dto.request.AddFavouriteRequest;
import propertyrental.platform.inquiry.api.dto.response.FavouriteResponse;
import propertyrental.platform.inquiry.application.service.FavouriteService;

@RestController
@RequestMapping("/api/v1/users/{userId}/favourites")
@RequiredArgsConstructor
public class FavouriteController {

    private final FavouriteService favouriteService;

    @GetMapping
    public List<FavouriteResponse> getFavourites(@PathVariable("userId") UUID userId) {

        return favouriteService.getFavourites(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavouriteResponse addFavourite(@PathVariable("userId")
                                          UUID userId,
                                          @Valid @RequestBody
                                          AddFavouriteRequest request) {

        return favouriteService.addFavourite(userId, request);
    }

    @DeleteMapping("/{rentalUnitId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavourite(@PathVariable("userId")
                                UUID userId,
                                @PathVariable("rentalUnitId")
                                UUID rentalUnitId) {

        favouriteService.removeFavourite(userId, rentalUnitId);
    }
}

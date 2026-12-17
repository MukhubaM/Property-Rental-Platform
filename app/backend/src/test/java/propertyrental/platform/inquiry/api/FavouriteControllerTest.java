package propertyrental.platform.inquiry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.inquiry.api.controller.FavouriteController;
import propertyrental.platform.inquiry.api.dto.request.AddFavouriteRequest;
import propertyrental.platform.inquiry.api.dto.response.FavouriteResponse;
import propertyrental.platform.inquiry.application.service.FavouriteService;
import propertyrental.platform.inquiry.domain.FavouriteAlreadyExistsException;
import propertyrental.platform.inquiry.domain.FavouriteNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteUserNotFoundException;

@WebMvcTest(FavouriteController.class)
class FavouriteControllerTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID UNIT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");
    private static final String BASE = "/api/v1/users/" + USER_ID + "/favourites";
    private static final String VALID_BODY = "{\"rentalUnitId\":\"" + UNIT_ID + "\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FavouriteService favouriteService;

    private FavouriteResponse response() {

        return new FavouriteResponse(USER_ID, UNIT_ID, NOW);
    }

    // ---- list ----
    @Test
    void listReturns200WithTheFavourites() throws Exception {
        when(favouriteService.getFavourites(USER_ID)).thenReturn(List.of(response()));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$[0].rentalUnitId").value(UNIT_ID.toString()))
                .andExpect(jsonPath("$[0].createdAt").exists());
    }

    @Test
    void listReturns200WithAnEmptyListWhenThereAreNone() throws Exception {
        when(favouriteService.getFavourites(USER_ID)).thenReturn(List.of());

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listReturns404WhenTheUserDoesNotExist() throws Exception {
        when(favouriteService.getFavourites(USER_ID)).thenThrow(new FavouriteUserNotFoundException(USER_ID));

        mockMvc.perform(get(BASE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void listReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/users/abc/favourites"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(favouriteService);
    }

    // ---- add ----
    @Test
    void addReturns201WithTheFavourite() throws Exception {
        when(favouriteService.addFavourite(eq(USER_ID), any(AddFavouriteRequest.class))).thenReturn(response());

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.rentalUnitId").value(UNIT_ID.toString()))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void addReturns400WhenTheRentalUnitIdIsMissing() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rentalUnitId").exists());

        verifyNoInteractions(favouriteService);
    }

    @Test
    void addReturns400WhenTheRentalUnitIdIsNotAUuid() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rentalUnitId\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(favouriteService);
    }

    @Test
    void addReturns404WhenTheUserDoesNotExist() throws Exception {
        when(favouriteService.addFavourite(eq(USER_ID), any(AddFavouriteRequest.class)))
                .thenThrow(new FavouriteUserNotFoundException(USER_ID));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void addReturns404WhenTheRentalUnitDoesNotExist() throws Exception {
        when(favouriteService.addFavourite(eq(USER_ID), any(AddFavouriteRequest.class)))
                .thenThrow(new FavouriteRentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void addReturns409WhenTheUnitIsAlreadyAFavourite() throws Exception {
        when(favouriteService.addFavourite(eq(USER_ID), any(AddFavouriteRequest.class)))
                .thenThrow(new FavouriteAlreadyExistsException(UNIT_ID));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Already a favourite"));
    }

    // ---- remove ----
    @Test
    void removeReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete(BASE + "/" + UNIT_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void removeReturns404WhenTheUserDoesNotExist() throws Exception {
        doThrow(new FavouriteUserNotFoundException(USER_ID))
                .when(favouriteService).removeFavourite(USER_ID, UNIT_ID);

        mockMvc.perform(delete(BASE + "/" + UNIT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void removeReturns404WhenTheUnitIsNotAFavourite() throws Exception {
        doThrow(new FavouriteNotFoundException(UNIT_ID))
                .when(favouriteService).removeFavourite(USER_ID, UNIT_ID);

        mockMvc.perform(delete(BASE + "/" + UNIT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Favourite not found"));
    }

    @Test
    void removeReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete("/api/v1/users/abc/favourites/" + UNIT_ID))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(favouriteService);
    }

    @Test
    void removeReturns400WhenTheRentalUnitIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete(BASE + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(favouriteService);
    }
}

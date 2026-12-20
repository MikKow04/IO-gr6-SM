package pl.put.poznan.transformer.rest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import pl.put.poznan.transformer.logic.SortingService;
import pl.put.poznan.transformer.rest.dto.SortRequest;
import pl.put.poznan.transformer.rest.dto.SortResponse;

/**
 * Udostępnia sortowanie danych przez REST API.
 *
 * <p>Endpoint {@code POST /api/sort} przyjmuje żądanie opisane przez
 * {@link SortRequest} i zwraca wyniki dla wybranych algorytmów.</p>
 */
@RestController
@RequestMapping("/api")
public class SortingController {

    private final SortingService sortingService;

    /**
     * Tworzy kontroler korzystający z podanej usługi sortującej.
     *
     * @param sortingService usługa wykonująca sortowanie
     */
    public SortingController(SortingService sortingService) {
        this.sortingService = sortingService;
    }

    /**
     * Sortuje wartości przekazane w żądaniu.
     *
     * @param request żądanie zawierające dane do sortowania i wybrane algorytmy
     * @return wyniki sortowania dla wybranych algorytmów
     * @throws ResponseStatusException gdy żądanie zawiera nieprawidłowe dane;
     *         odpowiedź API ma wtedy status HTTP 400
     */
    @PostMapping("/sort")
    public SortResponse sort(@RequestBody SortRequest request) {
        try {
            return new SortResponse(sortingService.sort(request));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }
}
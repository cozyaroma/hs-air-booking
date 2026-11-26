package airline.ui.page.search;

import airline.domain.flight.Airport;
import airline.domain.flight.Flight;
import airline.domain.seat.CabinClass;
import airline.exception.AirlineException;
import airline.service.FlightSearchService;
import airline.service.SearchCriteria;
import airline.service.SearchResult;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalLong;
import java.util.function.Function;

/** 여러 노선의 검색 결과를 비교한다. 각 결과는 예약에 필요한 개별 노선 정보를 갖는다. */
public final class DestinationSearch {
    private DestinationSearch() { }

    public record Offer(SearchResult result, Flight outbound, long estimatedTotal) { }

    public static OptionalLong lowestAdultFare(FlightSearchService search, Airport origin,
                                               List<Airport> destinations, LocalDate date,
                                               CabinClass cabin, boolean returning) {
        return destinations.stream()
                .map(destination -> returning
                        ? search.findLowestAdultPrice(destination, origin, date, cabin)
                        : search.findLowestAdultPrice(origin, destination, date, cabin))
                .flatMapToLong(OptionalLong::stream)
                .min();
    }

    public static List<Offer> findOffers(FlightSearchService search, List<Airport> destinations,
                                         Function<Airport, SearchCriteria> criteriaFor) throws AirlineException {
        List<Offer> offers = new ArrayList<>();
        for (Airport destination : destinations) {
            SearchCriteria criteria = criteriaFor.apply(destination);
            SearchResult result = search.search(criteria);
            for (Flight outbound : result.outbound()) {
                if (!criteria.isRoundTrip()) {
                    offers.add(new Offer(result, outbound, FareEstimate.legTotal(outbound, criteria)));
                    continue;
                }
                // 왕복에서는 이 항공권과 연결할 수 있는 같은 목적지의 오는 편만 비교한다.
                OptionalLong lowest = result.inboundOptionsFor(outbound).stream()
                        .mapToLong(inbound -> FareEstimate.itineraryTotal(outbound, inbound, criteria))
                        .min();
                lowest.ifPresent(total -> offers.add(new Offer(result, outbound, total)));
            }
        }
        offers.sort(Comparator.comparingLong(Offer::estimatedTotal)
                .thenComparing(offer -> offer.outbound().getDepartureTime()));
        return List.copyOf(offers);
    }
}

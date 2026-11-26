package airline.ui.page.search;

import airline.domain.flight.Flight;
import airline.domain.passenger.ChildPassenger;
import airline.service.SearchCriteria;
import airline.util.Formats;

/*
 * A파트 선택 화면의 항공권 요금 미리보기.
 * 공용 FareCalculator의 운임·세금 규칙을 따른다.
 * 좌석 추가요금과 수하물은 승객/좌석 화면 이후에 결정되므로 제외한다.
 */
public final class FareEstimate {
    private FareEstimate() { }

    public static long adultPrice(Flight flight, SearchCriteria criteria) {
        if (flight == null || criteria == null) return 0;
        double baseFare = flight.getAdultEconomyFare() * criteria.cabin().getFareMultiplier();
        return Formats.round100(baseFare) + flight.getTaxPerPassenger();
    }

    public static long legTotal(Flight flight, SearchCriteria criteria) {
        if (flight == null || criteria == null) return 0;
        double baseFare = flight.getAdultEconomyFare() * criteria.cabin().getFareMultiplier();
        long adult = Formats.round100(baseFare) + flight.getTaxPerPassenger();
        long child = Formats.round100(baseFare * ChildPassenger.FARE_RATE) + flight.getTaxPerPassenger();
        long infant = Formats.round100(baseFare * flight.getInfantFareRate());
        return adult * criteria.adults() + child * criteria.children() + infant * criteria.infants();
    }

    public static long itineraryTotal(Flight outbound, Flight inbound, SearchCriteria criteria) {
        return legTotal(outbound, criteria) + legTotal(inbound, criteria);
    }
}

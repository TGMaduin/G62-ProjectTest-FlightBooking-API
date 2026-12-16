package se.lexicon.flightbooking_api.seed;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RouteData {

    private RouteData() {
    }

    public record Definition(
            String airlineCode,
            String departureCode,
            String arrivalCode,
            String aircraftType,
            String flightNumber,
            LocalTime departureTime,
            int flightsPerWeek
    ) {
    }

    public static List<Definition> all() {
        List<Definition> routes = new ArrayList<>();
        Map<String, Integer> flightNumbers = new HashMap<>();

        DATA.lines()
                .filter(line -> !line.isBlank())
                .forEach(line -> {
                    String[] p = line.split("\\|");

                    String airline = p[0];
                    String hub = p[1];
                    String aircraft = p[2];
                    LocalTime time = LocalTime.parse(p[3]);
                    int frequency = Integer.parseInt(p[4]);

                    for (String destination : p[5].split(",")) {

                        int number = flightNumbers.merge(
                                airline, 100, (old, value) -> old + 2
                        );

                        routes.add(new Definition(
                                airline,
                                hub,
                                destination,
                                aircraft,
                                airline + number,
                                time,
                                frequency
                        ));

                        routes.add(new Definition(
                                airline,
                                destination,
                                hub,
                                aircraft,
                                airline + (number + 1),
                                time.plusHours(7),
                                frequency
                        ));
                    }
                });

        return List.copyOf(routes);
    }

    private static final String DATA = """
            SK|CPH|Airbus A320neo|08:00|7|ARN,OSL,GOT,LHR,BER,FRA,AMS,CDG,ATH,FCO
            SK|CPH|Airbus A350-900|12:00|7|JFK,ORD,IAD,BKK
            SK|CPH|ATR 72-600|07:00|7|BLL
            SK|ARN|Airbus A320neo|10:00|7|LHR,HEL,BER,AGP
            SK|ARN|Embraer E190|07:00|7|LLA,UME,MMX
            DY|OSL|Boeing 737-800|09:00|7|CPH,ARN,BGO,LGW,AGP
            D8|ARN|Boeing 737 MAX 8|13:00|5|CPH,LGW,BCN,PMI
            AY|HEL|Airbus A321neo|08:30|7|ARN,CPH,BER,LHR
            AY|HEL|Airbus A350-900|17:00|5|HND,ICN,SIN,DEL
            FI|KEF|Boeing 737 MAX 8|10:00|5|CPH,LHR,BOS
            BA|LHR|Airbus A320neo|07:30|7|CPH,ARN,CDG,AMS,EDI,ATH
            BA|LHR|Boeing 777-300ER|11:00|7|JFK,LAX,MIA,DXB,JNB
            BA|LHR|Airbus A330-300|15:00|5|BOS
            U2|LGW|Airbus A320|06:30|7|CPH,AMS,BCN,NCE,GVA
            FR|STN|Boeing 737-800|07:00|7|CPH,DUB,BGY,BER
            FR|BLL|Boeing 737-800|10:30|4|STN,AGP,KRK
            EI|DUB|Airbus A320neo|09:00|7|LHR,MAN,CDG
            EI|DUB|Airbus A330-300|12:00|5|JFK,BOS
            KL|AMS|Embraer E195-E2|08:00|7|CPH,GOT,BER,HAM,BRU
            KL|AMS|Boeing 787-9|11:30|5|JFK,GRU,CPT
            SN|BRU|Airbus A319|09:00|7|CPH,BER,PRG
            AF|CDG|Airbus A220-300|08:30|7|CPH,ARN,BER,LYS,NCE
            AF|CDG|Airbus A350-900|13:00|5|YUL,MEX,BOG,PVG
            LH|FRA|Airbus A320neo|09:00|7|CPH,ARN,OSL,BER,DUS,VIE
            LH|FRA|Boeing 787-9|12:00|7|JFK,EWR,ORD,SEA,DEL
            LH|MUC|Airbus A321neo|11:00|7|CPH,ARN,ATH,FCO
            EW|DUS|Airbus A320|08:00|5|CPH,PMI,AGP
            LX|ZRH|Airbus A220-300|08:00|7|CPH,ARN,GVA,VIE
            LX|ZRH|Boeing 777-300ER|13:00|5|JFK,SFO
            OS|VIE|Airbus A320|09:30|7|CPH,PRG,SOF,BEG
            IB|MAD|Airbus A320neo|09:00|7|CPH,BCN,LIS,AGP
            IB|MAD|Airbus A350-900|12:00|5|EZE,SCL,LIM
            VY|BCN|Airbus A320|07:00|7|CPH,ORY,PMI,AGP
            TP|LIS|Airbus A320neo|08:00|7|CPH,OPO,MAD
            TP|LIS|Airbus A330-300|12:00|5|GRU
            AZ|FCO|Airbus A320neo|08:00|7|CPH,MXP,VCE,NAP
            A3|ATH|Airbus A320neo|09:00|7|CPH,ARN,SKG,HER,CAI
            LO|WAW|Embraer E195-E2|08:00|7|CPH,ARN,KRK,RIX,TLL,VNO
            W6|BUD|Airbus A321neo|06:00|5|CPH,OTP,SOF,ZAG
            TK|IST|Airbus A321neo|08:00|7|CPH,ARN,BER,ATH,AMM
            TK|IST|Airbus A350-900|13:00|5|ADD,CMN,BOM,RUH,AUH
            EK|DXB|Airbus A380-800|08:00|7|LHR,CDG,SYD,MEL
            EK|DXB|Boeing 777-300ER|10:00|7|CPH,ARN,CAI,HKG
            QR|DOH|Airbus A350-900|09:00|7|CPH,ARN,BKK,NRT
            SQ|SIN|Airbus A350-900|10:00|5|CPH,LHR,ICN,SYD
            UA|EWR|Boeing 787-9|18:00|7|LHR,CDG,FRA
            UA|ORD|Boeing 737 MAX 8|09:00|7|SFO,LAX,SEA
            DL|ATL|Boeing 737-800|10:00|7|MIA,DFW,JFK
            DL|ATL|Airbus A330-300|17:00|5|LHR,AMS
            AC|YYZ|Boeing 787-9|18:00|5|LHR,CPH,YVR
            AC|YYZ|Airbus A220-300|09:00|7|YUL,BOS
            """;
}
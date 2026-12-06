package com.app.projectcecily;

import java.util.HashMap;
import java.util.Map;

public class FlightRouteDatabase {

    public static class Route {
        public String depIata;
        public String arrIata;
        public String depCity;
        public String arrCity;

        public Route(String depIata, String arrIata, String depCity, String arrCity) {
            this.depIata = depIata;
            this.arrIata = arrIata;
            this.depCity = depCity;
            this.arrCity = arrCity;
        }
    }

    private static final Map<String, Route> ROUTES = new HashMap<>();

    static {
        // Scoot
        add("TR439", "KCH", "SIN", "Kuching", "Singapore");
        add("TR438", "SIN", "KCH", "Singapore", "Kuching");
        add("TR425", "PEN", "SIN", "Penang", "Singapore");
        add("TR424", "SIN", "PEN", "Singapore", "Penang");
        add("TR491", "BKI", "SIN", "Kota Kinabalu", "Singapore");
        add("TR490", "SIN", "BKI", "Singapore", "Kota Kinabalu");

        // Malaysia Airlines
        add("MH721", "KUL", "CGK", "Kuala Lumpur", "Jakarta");
        add("MH720", "CGK", "KUL", "Jakarta", "Kuala Lumpur");
        add("MH2547", "KCH", "KUL", "Kuching", "Kuala Lumpur");
        add("MH2522", "KUL", "KCH", "Kuala Lumpur", "Kuching");
        add("MH2505", "KCH", "KUL", "Kuching", "Kuala Lumpur");
        add("MH2504", "KUL", "KCH", "Kuala Lumpur", "Kuching");
        add("MH2613", "BKI", "KUL", "Kota Kinabalu", "Kuala Lumpur");
        add("MH2612", "KUL", "BKI", "Kuala Lumpur", "Kota Kinabalu");

        // AirAsia
        add("AK5235", "KCH", "KUL", "Kuching", "Kuala Lumpur");
        add("AK5234", "KUL", "KCH", "Kuala Lumpur", "Kuching");
        add("AK5211", "KCH", "KUL", "Kuching", "Kuala Lumpur");
        add("AK5210", "KUL", "KCH", "Kuala Lumpur", "Kuching");
        add("AK1776", "SIN", "KCH", "Singapore", "Kuching");
        add("AK1777", "KCH", "SIN", "Kuching", "Singapore");
        add("AK702", "KUL", "SIN", "Kuala Lumpur", "Singapore");
        add("AK703", "SIN", "KUL", "Singapore", "Kuala Lumpur");

        // Singapore Airlines
        add("SQ107", "KUL", "SIN", "Kuala Lumpur", "Singapore");
        add("SQ108", "SIN", "KUL", "Singapore", "Kuala Lumpur");
        add("SQ105", "KUL", "SIN", "Kuala Lumpur", "Singapore");
        add("SQ106", "SIN", "KUL", "Singapore", "Kuala Lumpur");

        // Batik Air
        add("OD1003", "KCH", "KUL", "Kuching", "Kuala Lumpur");
        add("OD1002", "KUL", "KCH", "Kuala Lumpur", "Kuching");
        add("OD301", "KUL", "DPS", "Kuala Lumpur", "Bali");
        add("OD302", "DPS", "KUL", "Bali", "Kuala Lumpur");

        // Garuda Indonesia
        add("GA821", "KUL", "CGK", "Kuala Lumpur", "Jakarta");
        add("GA820", "CGK", "KUL", "Jakarta", "Kuala Lumpur");
        add("GA837", "SIN", "CGK", "Singapore", "Jakarta");
        add("GA836", "CGK", "SIN", "Jakarta", "Singapore");
    }

    private static void add(String flightNum, String depIata, String arrIata, String depCity, String arrCity) {
        ROUTES.put(flightNum.replaceAll("\\s+", "").toUpperCase(), new Route(depIata, arrIata, depCity, arrCity));
    }

    public static Route getRoute(String flightNumber) {
        if (flightNumber == null || flightNumber.trim().isEmpty()) return null;
        String cleanFn = flightNumber.replaceAll("\\s+", "").toUpperCase();

        if (ROUTES.containsKey(cleanFn)) {
            return ROUTES.get(cleanFn);
        }

        for (Map.Entry<String, Route> entry : ROUTES.entrySet()) {
            if (cleanFn.contains(entry.getKey()) || entry.getKey().contains(cleanFn)) {
                return entry.getValue();
            }
        }

        if (cleanFn.startsWith("TR")) {
            return new Route("KCH", "SIN", "Kuching", "Singapore");
        } else if (cleanFn.startsWith("MH") || cleanFn.startsWith("AK") || cleanFn.startsWith("OD") || cleanFn.startsWith("MY")) {
            if (cleanFn.contains("721") || cleanFn.contains("720") || cleanFn.contains("723")) {
                return new Route("KUL", "CGK", "Kuala Lumpur", "Jakarta");
            }
            return new Route("KCH", "KUL", "Kuching", "Kuala Lumpur");
        } else if (cleanFn.startsWith("SQ") || cleanFn.startsWith("3K")) {
            return new Route("KUL", "SIN", "Kuala Lumpur", "Singapore");
        } else if (cleanFn.startsWith("GA") || cleanFn.startsWith("QZ")) {
            return new Route("CGK", "SIN", "Jakarta", "Singapore");
        }

        return new Route("KCH", "KUL", "Kuching", "Kuala Lumpur");
    }
}

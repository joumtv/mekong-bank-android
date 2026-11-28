package com.mekongbank.app.util;

/** Catalogue of utility services (bills, top-up, tickets, hotels, shopping). */
public final class Services {
    private Services() {}

    public static final class Svc {
        public final String key, label, sub, codeLabel;
        public final String[] providers;
        public final boolean lookup;
        public final long[] quick;

        Svc(String key, String label, String sub, String codeLabel, String[] providers, boolean lookup, long[] quick) {
            this.key = key; this.label = label; this.sub = sub; this.codeLabel = codeLabel;
            this.providers = providers; this.lookup = lookup; this.quick = quick;
        }
    }

    public static final Svc[] ALL = {
            new Svc("topup", "Mobile top-up", "Top up any network", "Phone number",
                    new String[]{"Viettel", "Mobifone", "Vinaphone", "Vietnamobile"}, false,
                    new long[]{50_000, 100_000, 200_000, 500_000}),
            new Svc("electricity", "Electricity", "Pay your monthly bill", "Customer code",
                    new String[]{"EVN HCMC", "EVN Hanoi", "EVN Southern"}, true, null),
            new Svc("water", "Water", "Pay your monthly bill", "Customer code",
                    new String[]{"Sawaco", "Hawaco", "Biwase"}, true, null),
            new Svc("flight", "Flights", "Buy flight tickets", "Booking / flight code",
                    new String[]{"Vietnam Airlines", "VietJet Air", "Bamboo Airways"}, false, null),
            new Svc("movie", "Movie tickets", "Find your next film", "Movie and showtime",
                    new String[]{"CGV", "Lotte Cinema", "Galaxy Cinema"}, false, null),
            new Svc("hotel", "Hotels", "Book a room", "Hotel / booking reference",
                    new String[]{"Agoda", "Booking.com", "Traveloka"}, false, null),
            new Svc("shop", "Shopping", "Pay on e-commerce", "Order number",
                    new String[]{"Shopee", "Lazada", "Tiki"}, false, null),
    };

    public static Svc find(String key) {
        for (Svc s : ALL) if (s.key.equals(key)) return s;
        return ALL[0];
    }
}

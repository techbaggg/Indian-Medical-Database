package com.drgenz;

/** One listing of the Indian Medicine Prices module (pure Java). Price is the listed MRP in rupees. */
public final class PriceItem {
    public final String name;
    public final double mrp;
    public final String pack;      // e.g. "strip of 10 tablets", "" when unknown
    public final boolean rx;       // what the source page said ("Prescription Required"); not legal advice
    public final String maker;     // "" when unknown
    public final String comp;      // active ingredients with strengths, "" when unknown
    final String key;              // lower-case name, used for matching
    final String compKey;          // lower-case composition

    /** From a price-file line: the key is already the lower-case name. */
    PriceItem(String key, String name, double mrp, String pack, boolean rx, String maker, String comp) {
        this.name = name == null ? "" : name;
        this.mrp = mrp;
        this.pack = pack == null ? "" : pack;
        this.rx = rx;
        this.maker = maker == null ? "" : maker;
        this.comp = comp == null ? "" : comp;
        this.key = key;
        this.compKey = this.comp.isEmpty() ? "" : PriceLogic.norm(this.comp);
    }

    public PriceItem(String name, double mrp, String pack, boolean rx, String maker, String comp) {
        this.name = name == null ? "" : name;
        this.mrp = mrp;
        this.pack = pack == null ? "" : pack;
        this.rx = rx;
        this.maker = maker == null ? "" : maker;
        this.comp = comp == null ? "" : comp;
        this.key = PriceLogic.norm(this.name);
        this.compKey = PriceLogic.norm(this.comp);
    }

    boolean sameListing(PriceItem o) {
        return o != null && key.equals(o.key) && maker.equals(o.maker) && pack.equals(o.pack) && Double.compare(mrp, o.mrp) == 0;
    }
}

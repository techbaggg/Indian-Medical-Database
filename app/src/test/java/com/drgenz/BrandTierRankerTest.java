package com.drgenz;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class BrandTierRankerTest {

    @Test
    public void brandTiersRankedCorrectly() {
        assertEquals(1, BrandTierRanker.getBrandTier("pan 40 tablet"));
        assertEquals(1, BrandTierRanker.getBrandTier("pan-40"));
        assertEquals(1, BrandTierRanker.getBrandTier("augmentin 625 duo"));
        assertEquals(1, BrandTierRanker.getBrandTier("foracort 200 rotacap"));
        assertEquals(1, BrandTierRanker.getBrandTier("liv 52 syrup"));
        assertEquals(1, BrandTierRanker.getBrandTier("zerodol-sp tablet"));

        assertEquals(2, BrandTierRanker.getBrandTier("clavam 625 tablet"));
        assertEquals(2, BrandTierRanker.getBrandTier("pan-d capsule"));
        assertEquals(2, BrandTierRanker.getBrandTier("pan d"));
        assertEquals(2, BrandTierRanker.getBrandTier("monocef 1g injection"));
        assertEquals(2, BrandTierRanker.getBrandTier("betadine ointment"));
        assertEquals(2, BrandTierRanker.getBrandTier("electral powder"));

        assertEquals(3, BrandTierRanker.getBrandTier("dolo 650 tablet"));
        assertEquals(3, BrandTierRanker.getBrandTier("dolo-650"));
        assertEquals(3, BrandTierRanker.getBrandTier("calpol 500 tablet"));
        assertEquals(3, BrandTierRanker.getBrandTier("shelcal 500 tablet"));
        assertEquals(3, BrandTierRanker.getBrandTier("telma 40 tablet"));

        assertEquals(4, BrandTierRanker.getBrandTier("azithral 500 tablet"));
        assertEquals(4, BrandTierRanker.getBrandTier("omez 20 capsule"));
        assertEquals(4, BrandTierRanker.getBrandTier("aciloc 150 tablet"));
        assertEquals(4, BrandTierRanker.getBrandTier("asthalin inhaler"));

        assertEquals(5, BrandTierRanker.getBrandTier("dexorange syrup"));
        assertEquals(5, BrandTierRanker.getBrandTier("montair-lc tablet"));
        assertEquals(5, BrandTierRanker.getBrandTier("allegra 120mg tablet"));
        assertEquals(5, BrandTierRanker.getBrandTier("combiflam tablet"));
        assertEquals(5, BrandTierRanker.getBrandTier("zincovit tablet"));

        // Unranked / PCD brand defaults to Tier 6
        assertEquals(6, BrandTierRanker.getBrandTier("obscuregeneric 100"));
        assertEquals(6, BrandTierRanker.getBrandTier(null));
        assertEquals(6, BrandTierRanker.getBrandTier(""));
    }

    @Test
    public void companyTiersRankedCorrectly() {
        // Tier 1 companies
        assertEquals(1, BrandTierRanker.getCompanyTier("Sun Pharmaceutical Industries Ltd"));
        assertEquals(1, BrandTierRanker.getCompanyTier("Cipla Ltd"));
        assertEquals(1, BrandTierRanker.getCompanyTier("Alkem Laboratories Ltd"));
        assertEquals(1, BrandTierRanker.getCompanyTier("Dr. Reddy's Laboratories"));
        assertEquals(1, BrandTierRanker.getCompanyTier("Abbott India Ltd"));

        // Tier 2 companies
        assertEquals(2, BrandTierRanker.getCompanyTier("Micro Labs Ltd"));
        assertEquals(2, BrandTierRanker.getCompanyTier("GlaxoSmithKline Pharmaceuticals Ltd"));
        assertEquals(2, BrandTierRanker.getCompanyTier("Zydus Healthcare"));
        assertEquals(2, BrandTierRanker.getCompanyTier("IPCA Laboratories"));
        assertEquals(2, BrandTierRanker.getCompanyTier("Alembic Pharmaceuticals Ltd"));

        // Tier 3 companies
        assertEquals(3, BrandTierRanker.getCompanyTier("FDC Limited"));
        assertEquals(3, BrandTierRanker.getCompanyTier("Sanofi India Ltd"));
        assertEquals(3, BrandTierRanker.getCompanyTier("Himalaya Wellness Company"));

        // Tier 4 companies
        assertEquals(4, BrandTierRanker.getCompanyTier("Win-Medicare Pvt Ltd"));
        assertEquals(4, BrandTierRanker.getCompanyTier("AstraZeneca Pharma India Ltd"));

        // Tier 5 companies
        assertEquals(5, BrandTierRanker.getCompanyTier("J.B. Chemicals & Pharmaceuticals Ltd"));
        assertEquals(5, BrandTierRanker.getCompanyTier("Apex Laboratories Pvt Ltd"));

        // Unknown manufacturer
        assertEquals(6, BrandTierRanker.getCompanyTier("ABC Generic Pharma"));
        assertEquals(6, BrandTierRanker.getCompanyTier(null));
        assertEquals(6, BrandTierRanker.getCompanyTier(""));
    }

    @Test
    public void panBrandOrderingRanksTier1AheadOfTier2AndTier6() {
        PriceItem pan40 = new PriceItem("Pan 40 Tablet", 150.0, "strip of 15 tablets", true, "Alkem Laboratories Ltd", "Pantoprazole (40mg)");
        PriceItem panD = new PriceItem("Pan-D Capsule", 199.0, "strip of 15 capsules", true, "Alkem Laboratories Ltd", "Pantoprazole (40mg) + Domperidone (30mg)");
        PriceItem panacid = new PriceItem("Panacid 40 Tablet", 45.0, "strip of 10 tablets", true, "Unknown PCD Pharma", "Pantoprazole (40mg)");

        List<PriceItem> items = new ArrayList<>(Arrays.asList(panacid, panD, pan40));
        BrandTierRanker.sort(items, "pan");

        // Pan 40 (Tier 1 brand, Tier 1 company) must rank #1
        assertEquals("Pan 40 Tablet", items.get(0).name);
        // Pan-D (Tier 2 brand, Tier 1 company) must rank #2
        assertEquals("Pan-D Capsule", items.get(1).name);
        // Panacid (Tier 6 brand, Tier 6 company) ranks last
        assertEquals("Panacid 40 Tablet", items.get(2).name);
    }

    @Test
    public void saltSearchParacetamolSurfacesTopBrandsFirst() {
        PriceItem dolo = new PriceItem("Dolo 650 Tablet", 34.0, "strip of 15 tablets", false, "Micro Labs Ltd", "Paracetamol (650mg)");
        PriceItem calpol = new PriceItem("Calpol 500 Tablet", 16.0, "strip of 15 tablets", false, "GlaxoSmithKline Pharmaceuticals Ltd", "Paracetamol (500mg)");
        PriceItem genericPara = new PriceItem("Z-Para 500 Tablet", 10.0, "strip of 10 tablets", false, "Small Local Labs", "Paracetamol (500mg)");

        List<PriceItem> items = new ArrayList<>(Arrays.asList(genericPara, calpol, dolo));
        // Search by composition/salt name "paracetamol"
        BrandTierRanker.sort(items, "paracetamol");

        // Dolo and Calpol (Tier 3 brands from Tier 2 companies) must beat unranked Z-Para
        assertTrue(items.get(0).name.equals("Calpol 500 Tablet") || items.get(0).name.equals("Dolo 650 Tablet"));
        assertTrue(items.get(1).name.equals("Calpol 500 Tablet") || items.get(1).name.equals("Dolo 650 Tablet"));
        assertEquals("Z-Para 500 Tablet", items.get(2).name);
    }

    @Test
    public void pagingExtractsBatchesOfTen() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < 25; i++) list.add(i);

        List<Integer> page0 = BrandTierRanker.getPage(list, 0);
        assertEquals(10, page0.size());
        assertEquals(Integer.valueOf(0), page0.get(0));
        assertEquals(Integer.valueOf(9), page0.get(9));

        List<Integer> page1 = BrandTierRanker.getPage(list, 1);
        assertEquals(10, page1.size());
        assertEquals(Integer.valueOf(10), page1.get(0));
        assertEquals(Integer.valueOf(19), page1.get(9));

        List<Integer> page2 = BrandTierRanker.getPage(list, 2);
        assertEquals(5, page2.size());
        assertEquals(Integer.valueOf(20), page2.get(0));
        assertEquals(Integer.valueOf(24), page2.get(4));

        List<Integer> page3 = BrandTierRanker.getPage(list, 3);
        assertTrue(page3.isEmpty());
    }
}

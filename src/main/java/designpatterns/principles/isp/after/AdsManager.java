package designpatterns.principles.isp.after;

/** Papel: campanhas de anúncio. Um método novo de anúncios muda só quem anuncia. */
public interface AdsManager {

    void createCampaign(String name, long budgetCents);

    String campaignReport(String name);
}

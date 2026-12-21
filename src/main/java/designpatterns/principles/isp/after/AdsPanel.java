package designpatterns.principles.isp.after;

/** O painel de anúncios: o único cliente de AdsManager. */
public final class AdsPanel {

    private final AdsManager ads;

    public AdsPanel(AdsManager ads) {
        this.ads = ads;
    }

    public String launch(String name, long budgetCents) {
        ads.createCampaign(name, budgetCents);
        return ads.campaignReport(name);
    }
}

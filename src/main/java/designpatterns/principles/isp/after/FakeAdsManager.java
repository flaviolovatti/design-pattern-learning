package designpatterns.principles.isp.after;

import java.util.ArrayList;
import java.util.List;

/** O fake do teste do AdsPanel. Junto com a MegaMarket, é tudo o que muda quando AdsManager ganha um método. */
public final class FakeAdsManager implements AdsManager {

    private final List<String> created = new ArrayList<>();

    public List<String> created() { return created; }

    @Override public void createCampaign(String name, long budgetCents) { created.add(name); }
    @Override public String campaignReport(String name) { return "fake:" + name; }
}

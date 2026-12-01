package com.diplomatecraft.client;

import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.flag.FlagManager;
import com.diplomatecraft.games.PoliticalGamesSystem;
import com.diplomatecraft.legislation.LegislationSystem;
import com.diplomatecraft.legislation.VoteChoice;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.politics.Ideology;
import com.diplomatecraft.politics.PoliticsSystem;
import com.diplomatecraft.world.DiplomateWorldData;
import com.diplomatecraft.world.SettlementAndEconomySystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DiplomateHubScreen extends Screen {

    public enum Section {
        ELECTIONS("elections"),
        BILLS("bills"),
        PARTIES("parties"),
        COALITIONS("coalitions"),
        POLITICAL_GAMES("political_games"),
        RATINGS("ratings"),
        FLAGS("flags"),
        SETTLEMENTS("settlements");

        public final String key;

        Section(String key) {
            this.key = key;
        }
    }

    private Section currentSection = Section.ELECTIONS;
    private EditBox inputTitleBox;
    private EditBox inputDescBox;
    private int selectedFlagIndex = 0;
    private int selectedIdeologyIndex = 0;

    public DiplomateHubScreen() {
        super(Component.translatable("screen.diplomatecraft.hub.title"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int leftNavX = 12;
        int topNavY = 24;
        int navW = 112;
        int navH = 18;

        Section[] sections = Section.values();
        for (int i = 0; i < sections.length; i++) {
            Section sec = sections[i];
            Button navBtn = Button.builder(
                    Component.translatable("screen.diplomatecraft.tab." + sec.key),
                    b -> {
                        this.currentSection = sec;
                        init();
                    }
            ).bounds(leftNavX, topNavY + i * (navH + 2), navW, navH).build();
            navBtn.active = (currentSection != sec);
            addRenderableWidget(navBtn);
        }

        int contentX = 136;
        int contentY = 28;
        DiplomateWorldData data = ClientWorldV11Cache.getData();

        switch (currentSection) {
            case ELECTIONS -> initElectionsTab(contentX, contentY, data);
            case BILLS -> initBillsTab(contentX, contentY, data);
            case PARTIES -> initPartiesTab(contentX, contentY, data);
            case COALITIONS -> initCoalitionsTab(contentX, contentY, data);
            case POLITICAL_GAMES -> initPoliticalGamesTab(contentX, contentY, data);
            case RATINGS -> initRatingsTab(contentX, contentY, data);
            case FLAGS -> initFlagsTab(contentX, contentY);
            case SETTLEMENTS -> initSettlementsTab(contentX, contentY, data);
        }
    }

    private void initElectionsTab(int x, int y, DiplomateWorldData data) {
        boolean cancelled = data.getWarAndRegime().areElectionsCancelled();

        Button nominateBtn = Button.builder(
                Component.translatable("button.diplomatecraft.nominate"),
                b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("NOMINATE_PRESIDENT", "", "", 0, minecraft.player.blockPosition()))
        ).bounds(x, y, 140, 20).build();
        nominateBtn.active = !cancelled;
        addRenderableWidget(nominateBtn);

        Button repeatBtn = Button.builder(
                Component.translatable("button.diplomatecraft.repeat_election"),
                b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("REPEAT_PRESIDENT_ELECTION", "", "", 0, minecraft.player.blockPosition()))
        ).bounds(x + 146, y, 140, 20).build();
        repeatBtn.active = !cancelled;
        addRenderableWidget(repeatBtn);

        ElectionSystem.Election presElection = data.getElections().getOrCreateElection(ElectionType.PRESIDENT);
        int rowY = y + 48;
        for (ElectionSystem.Candidate c : presElection.candidates) {
            Button voteBtn = Button.builder(
                    Component.translatable("button.diplomatecraft.vote_for", c.displayName, c.votes),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_PRESIDENT", c.id, "", 0, minecraft.player.blockPosition()))
            ).bounds(x, rowY, 210, 18).build();
            voteBtn.active = presElection.open && !cancelled;
            addRenderableWidget(voteBtn);
            rowY += 22;
        }
    }

    private void initBillsTab(int x, int y, DiplomateWorldData data) {
        inputTitleBox = new EditBox(font, x, y, 160, 18, Component.translatable("gui.diplomatecraft.bill.title_hint"));
        inputDescBox = new EditBox(font, x + 166, y, 160, 18, Component.translatable("gui.diplomatecraft.bill.desc_hint"));
        addRenderableWidget(inputTitleBox);
        addRenderableWidget(inputDescBox);

        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.create_bill"),
                b -> {
                    String title = inputTitleBox.getValue().trim();
                    String desc = inputDescBox.getValue().trim();
                    if (!title.isEmpty()) {
                        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("CREATE_BILL", title, desc, 0, minecraft.player.blockPosition()));
                    }
                }
        ).bounds(x, y + 22, 130, 18).build());

        List<LegislationSystem.Bill> bills = data.getLegislation().getBills();
        int rowY = y + 50;
        for (int i = 0; i < Math.min(4, bills.size()); i++) {
            LegislationSystem.Bill bill = bills.get(i);
            String idStr = bill.id.toString();

            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.vote_for_short"),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL", idStr, VoteChoice.FOR.name(), 0, minecraft.player.blockPosition()))
            ).bounds(x, rowY, 54, 16).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.vote_against_short"),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL", idStr, VoteChoice.AGAINST.name(), 0, minecraft.player.blockPosition()))
            ).bounds(x + 58, rowY, 64, 16).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.vote_abstain_short"),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL", idStr, VoteChoice.ABSTAIN.name(), 0, minecraft.player.blockPosition()))
            ).bounds(x + 126, rowY, 68, 16).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.sign_law"),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SIGN_BILL", idStr, "", 4, minecraft.player.blockPosition()))
            ).bounds(x + 198, rowY, 62, 16).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.veto_law"),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VETO_BILL", idStr, "", 0, minecraft.player.blockPosition()))
            ).bounds(x + 264, rowY, 56, 16).build());

            rowY += 32;
        }
    }

    private void initPartiesTab(int x, int y, DiplomateWorldData data) {
        Ideology[] allIdeologies = Ideology.values();
        Ideology chosen = allIdeologies[selectedIdeologyIndex % allIdeologies.length];
        String rulingParty = data.getPolitics().getRulingPartyName();

        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.cycle_ideology", Component.translatable(chosen.getTranslationKey())),
                b -> {
                    selectedIdeologyIndex = (selectedIdeologyIndex + 1) % allIdeologies.length;
                    init();
                }
        ).bounds(x, y, 220, 20).build());

        Button applyIdeology = Button.builder(
                Component.translatable("button.diplomatecraft.set_ideology"),
                b -> {
                    if (!rulingParty.isEmpty()) {
                        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SET_IDEOLOGY", rulingParty, chosen.getId(), 0, minecraft.player.blockPosition()));
                    }
                }
        ).bounds(x, y + 24, 160, 18).build();
        applyIdeology.active = !rulingParty.isEmpty();
        addRenderableWidget(applyIdeology);
    }

    private void initCoalitionsTab(int x, int y, DiplomateWorldData data) {
        inputTitleBox = new EditBox(font, x, y, 170, 18, Component.translatable("gui.diplomatecraft.coalition.name_hint"));
        addRenderableWidget(inputTitleBox);

        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.create_coalition"),
                b -> {
                    String cname = inputTitleBox.getValue().trim();
                    if (!cname.isEmpty()) {
                        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("CREATE_COALITION", cname, data.getPolitics().getRulingPartyName(), 0, minecraft.player.blockPosition()));
                    }
                }
        ).bounds(x + 176, y, 130, 18).build());

        List<PoliticsSystem.Coalition> list = data.getPolitics().getCoalitions();
        int rowY = y + 28;
        for (int i = 0; i < Math.min(4, list.size()); i++) {
            PoliticsSystem.Coalition c = list.get(i);
            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.make_ruling_coalition", c.name),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SWITCH_RULING_COALITION", c.id.toString(), "", 0, minecraft.player.blockPosition()))
            ).bounds(x, rowY, 210, 18).build());
            rowY += 22;
        }
    }

    private void initPoliticalGamesTab(int x, int y, DiplomateWorldData data) {
        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.start_political_game"),
                b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("START_POLITICAL_GAME", "", "", 12, minecraft.player.blockPosition()))
        ).bounds(x, y, 210, 20).build());
    }

    private void initRatingsTab(int x, int y, DiplomateWorldData data) {
        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.start_rally"),
                b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("START_RALLY", "rally.diplomatecraft.default_reason", "", 0, minecraft.player.blockPosition()))
        ).bounds(x, y, 200, 20).build());
    }

    private void initFlagsTab(int x, int y) {
        List<String> allFlags = FlagManager.getAllFlags();
        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.refresh_flags"),
                b -> {
                    ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("REFRESH_FLAGS", "", "", 0, minecraft.player.blockPosition()));
                    FlagManager.reloadCustomFlags();
                    init();
                }
        ).bounds(x, y, 180, 20).build());

        if (!allFlags.isEmpty()) {
            addRenderableWidget(Button.builder(
                    Component.translatable("button.diplomatecraft.next_flag", allFlags.get(selectedFlagIndex % allFlags.size())),
                    b -> {
                        selectedFlagIndex = (selectedFlagIndex + 1) % allFlags.size();
                        init();
                    }
            ).bounds(x, y + 26, 250, 20).build());
        }
    }

    private void initSettlementsTab(int x, int y, DiplomateWorldData data) {
        inputTitleBox = new EditBox(font, x, y, 150, 18, Component.translatable("gui.diplomatecraft.settlement.name_hint"));
        addRenderableWidget(inputTitleBox);

        addRenderableWidget(Button.builder(
                Component.translatable("button.diplomatecraft.register_city"),
                b -> {
                    String name = inputTitleBox.getValue().trim();
                    if (!name.isEmpty() && minecraft.player != null) {
                        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket(
                                "REGISTER_SETTLEMENT", name, SettlementAndEconomySystem.SettlementType.CITY.name(), 0, minecraft.player.blockPosition()
                        ));
                    }
                }
        ).bounds(x + 156, y, 115, 18).build());

        List<SettlementAndEconomySystem.Settlement> settlements = data.getSettlementsAndEconomy().getSettlements();
        int rowY = y + 28;
        for (int i = 0; i < Math.min(4, settlements.size()); i++) {
            SettlementAndEconomySystem.Settlement s = settlements.get(i);
            Button capBtn = Button.builder(
                    Component.translatable("button.diplomatecraft.make_capital", s.name),
                    b -> ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("MAKE_CAPITAL", s.id.toString(), "", 0, s.centerPos))
            ).bounds(x, rowY, 220, 18).build();
            capBtn.active = (s.type != SettlementAndEconomySystem.SettlementType.CAPITAL);
            addRenderableWidget(capBtn);
            rowY += 22;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawString(font, title, 12, 8, 0xFFFFFF, false);

        DiplomateWorldData data = ClientWorldV11Cache.getData();
        int infoX = 136;
        int infoY = 18;

        switch (currentSection) {
            case ELECTIONS -> {
                graphics.drawString(font, Component.translatable("info.diplomatecraft.president",
                        data.getElections().getCurrentPresidentName().isEmpty() ? "-" : data.getElections().getCurrentPresidentName()), infoX, infoY, 0xE0E0E0, false);
                graphics.drawString(font, Component.translatable("info.diplomatecraft.pm",
                        data.getElections().getCurrentPrimeMinisterName().isEmpty() ? "-" : data.getElections().getCurrentPrimeMinisterName()), infoX + 160, infoY, 0xE0E0E0, false);
            }
            case BILLS -> {
                graphics.drawString(font, Component.translatable("info.diplomatecraft.enacted_count",
                        data.getLegislation().getEnactedLaws().size()), infoX, infoY, 0xA8F0A8, false);
            }
            case PARTIES -> {
                String ruling = data.getPolitics().getRulingPartyName();
                Ideology ideo = data.getPolitics().getPartyIdeology(ruling);
                graphics.drawString(font, Component.translatable("info.diplomatecraft.party_ideology",
                        ruling.isEmpty() ? "-" : ruling, Component.translatable(ideo.getTranslationKey())), infoX, infoY, 0xE0E0E0, false);
            }
            case COALITIONS -> {
                String govCoalition = data.getPolitics().getRulingCoalition().map(c -> c.name).orElse("-");
                graphics.drawString(font, Component.translatable("info.diplomatecraft.ruling_coalition", govCoalition), infoX, infoY, 0xE0E0E0, false);
            }
            case POLITICAL_GAMES -> {
                List<PoliticalGamesSystem.PoliticalCharacter> chars = data.getPoliticalGames().getCharacters();
                int drawY = infoY + 34;
                for (int i = 0; i < Math.min(6, chars.size()); i++) {
                    PoliticalGamesSystem.PoliticalCharacter pc = chars.get(i);
                    graphics.drawString(font, Component.translatable("info.diplomatecraft.character_line",
                            pc.getFullName(),
                            Component.translatable(pc.nationality.getTranslationKey()),
                            Component.translatable(pc.ideology.getTranslationKey())), infoX, drawY, 0xFFFFFF, false);
                    drawY += 14;
                }
            }
            case RATINGS -> {
                String ruling = data.getPolitics().getRulingPartyName();
                int rating = data.getPolitics().getPartyRating(ruling);
                int unrest = data.getPolitics().getPublicUnrest();
                double gdp = data.getSettlementsAndEconomy().getGdp();
                int econ = data.getSettlementsAndEconomy().getEconomyHealth();
                graphics.drawString(font, Component.translatable("info.diplomatecraft.ratings_summary",
                        rating, unrest, String.format(Locale.US, "%.1f", gdp), econ), infoX, infoY, 0xFFFFFF, false);
            }
            case FLAGS -> {
                graphics.drawString(font, Component.translatable("info.diplomatecraft.custom_flags_dir",
                        FlagManager.getCustomFlagsDirectory().toString()), infoX, infoY + 54, 0xCCCCCC, false);
            }
            case SETTLEMENTS -> {
                graphics.drawString(font, Component.translatable("info.diplomatecraft.economy_line",
                        String.format(Locale.US, "%.1f", data.getSettlementsAndEconomy().getGdp()),
                        data.getSettlementsAndEconomy().getEconomyHealth()), infoX, infoY, 0xFFFFFF, false);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
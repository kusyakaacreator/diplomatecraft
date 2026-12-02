package com.diplomatecraft.client;

import com.diplomatecraft.election.ElectionSystem;
import com.diplomatecraft.election.ElectionType;
import com.diplomatecraft.flag.FlagManager;
import com.diplomatecraft.games.PoliticalGamesSystem;
import com.diplomatecraft.government.CabinetSystem;
import com.diplomatecraft.legislation.LegislationSystem;
import com.diplomatecraft.legislation.VoteChoice;
import com.diplomatecraft.network.ModNetworkV11;
import com.diplomatecraft.politics.AlliancePathSystem;
import com.diplomatecraft.politics.Ideology;
import com.diplomatecraft.politics.PoliticsSystem;
import com.diplomatecraft.world.DiplomateWorldData;
import com.diplomatecraft.world.SettlementAndEconomySystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DiplomateHubScreen extends Screen {
    public enum Section { ELECTIONS("elections"), BILLS("bills"), PARTIES("parties"), COALITIONS("coalitions"), POLITICAL_GAMES("political_games"), RATINGS("ratings"), FLAGS("flags"), SETTLEMENTS("settlements"), ALLIANCES("alliances"), MINISTERS("ministers");
        public final String key; Section(String key){this.key=key;}
    }
    private Section currentSection=Section.ELECTIONS;
    private EditBox inputTitleBox,inputDescBox;
    private int selectedFlagIndex,selectedIdeologyIndex,selectedPartyIndex,selectedRoleIndex,selectedCandidateIndex,characterPage;
    private DiplomateWorldData displayedData;
    public DiplomateHubScreen(){super(Component.translatable("screen.diplomatecraft.hub.title"));}
    @Override protected void init(){
        clearWidgets();int leftNavX=12,topNavY=24,navW=112,navH=18;Section[] sections=Section.values();
        for(int i=0;i<sections.length;i++){Section section=sections[i];addRenderableWidget(Button.builder(Component.translatable("screen.diplomatecraft.tab."+section.key),b->{currentSection=section;init();}).bounds(leftNavX,topNavY+i*(navH+2),navW,navH).build());}
        int x=136,y=28;DiplomateWorldData data=ClientWorldV11Cache.getData();displayedData=data;
        switch(currentSection){case ELECTIONS->initElectionsTab(x,y,data);case BILLS->initBillsTab(x,y,data);case PARTIES->initPartiesTab(x,y,data);case COALITIONS->initCoalitionsTab(x,y,data);case POLITICAL_GAMES->initPoliticalGamesTab(x,y,data);case RATINGS->initRatingsTab(x,y,data);case FLAGS->initFlagsTab(x,y);case SETTLEMENTS->initSettlementsTab(x,y,data);case ALLIANCES->initAllianceTab(x,y,data);case MINISTERS->initMinistersTab(x,y,data);}
    }
    private void initElectionsTab(int x,int y,DiplomateWorldData data){boolean cancelled=data.getWarAndRegime().areElectionsCancelled();Button nominate=Button.builder(Component.translatable("button.diplomatecraft.nominate"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("NOMINATE_PRESIDENT","","",0,minecraft.player.blockPosition()))).bounds(x,y,140,20).build();nominate.active=!cancelled;addRenderableWidget(nominate);Button repeat=Button.builder(Component.translatable("button.diplomatecraft.repeat_election"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("REPEAT_PRESIDENT_ELECTION","","",0,minecraft.player.blockPosition()))).bounds(x+146,y,140,20).build();repeat.active=!cancelled;addRenderableWidget(repeat);ElectionSystem.Election election=data.getElections().getOrCreateElection(ElectionType.PRESIDENT);int row=y+48;for(ElectionSystem.Candidate c:election.candidates){Button vote=Button.builder(Component.translatable("button.diplomatecraft.vote_for",c.displayName,c.votes),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_PRESIDENT",c.id,"",0,minecraft.player.blockPosition()))).bounds(x,row,210,18).build();vote.active=election.open&&!cancelled;addRenderableWidget(vote);row+=22;}}
    private void initBillsTab(int x,int y,DiplomateWorldData data){inputTitleBox=new EditBox(font,x,y,160,18,Component.translatable("gui.diplomatecraft.bill.title_hint"));inputDescBox=new EditBox(font,x+166,y,160,18,Component.translatable("gui.diplomatecraft.bill.desc_hint"));inputTitleBox.setHint(Component.translatable("gui.diplomatecraft.bill.title_hint"));inputDescBox.setHint(Component.translatable("gui.diplomatecraft.bill.desc_hint"));addRenderableWidget(inputTitleBox);addRenderableWidget(inputDescBox);addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.create_bill"),b->{String title=inputTitleBox.getValue().trim(),desc=inputDescBox.getValue().trim();if(!title.isEmpty())ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("CREATE_BILL",title,desc,0,minecraft.player.blockPosition()));}).bounds(x,y+22,130,18).build());List<LegislationSystem.Bill>bills=data.getLegislation().getBills();int row=y+50;for(int i=0;i<Math.min(4,bills.size());i++){LegislationSystem.Bill bill=bills.get(i);String id=bill.id.toString();addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.vote_for_short"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL",id,VoteChoice.FOR.name(),0,minecraft.player.blockPosition()))).bounds(x,row,54,16).build());addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.vote_against_short"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL",id,VoteChoice.AGAINST.name(),0,minecraft.player.blockPosition()))).bounds(x+58,row,64,16).build());addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.vote_abstain_short"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_BILL",id,VoteChoice.ABSTAIN.name(),0,minecraft.player.blockPosition()))).bounds(x+126,row,68,16).build());addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.sign_law"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SIGN_BILL",id,"",4,minecraft.player.blockPosition()))).bounds(x+198,row,62,16).build());addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.veto_law"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VETO_BILL",id,"",0,minecraft.player.blockPosition()))).bounds(x+264,row,56,16).build());row+=32;}}
    private void initPartiesTab(int x,int y,DiplomateWorldData data){Ideology[] ideologies=Ideology.values();Ideology selected=ideologies[selectedIdeologyIndex%ideologies.length];String ruling=data.getPolitics().getRulingPartyName();addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.cycle_ideology",Component.translatable(selected.getTranslationKey())),b->{selectedIdeologyIndex=(selectedIdeologyIndex+1)%ideologies.length;init();}).bounds(x,y,220,20).build());Button apply=Button.builder(Component.translatable("button.diplomatecraft.set_ideology"),b->{if(!ruling.isEmpty())ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SET_IDEOLOGY",ruling,selected.getId(),0,minecraft.player.blockPosition()));}).bounds(x,y+24,160,18).build();apply.active=!ruling.isEmpty();addRenderableWidget(apply);
        List<String> parties=new ArrayList<>(data.getPolitics().getPartyIdeologies().keySet());if(!ruling.isBlank()&&!parties.contains(ruling))parties.add(ruling);
        String selectedParty=parties.isEmpty()?"":parties.get(Math.floorMod(selectedPartyIndex,parties.size()));
        AlliancePathSystem paths=data.getAlliancePaths();AlliancePathSystem.Path selectedPath=paths.getPartyCourse(selectedParty);
        Button cycleParty=Button.builder(Component.translatable("button.diplomatecraft.party_path",selectedParty.isEmpty()?"-":selectedParty,Component.translatable(selectedPath.getTranslationKey())),b->{if(!parties.isEmpty()){selectedPartyIndex=(selectedPartyIndex+1)%parties.size();init();}}).bounds(x,y+48,260,18).build();cycleParty.active=!parties.isEmpty();addRenderableWidget(cycleParty);
        AlliancePathSystem.Path[] courses=AlliancePathSystem.Path.values();for(int i=0;i<courses.length;i++){AlliancePathSystem.Path path=courses[i];Button choose=Button.builder(Component.translatable(path.getTranslationKey()),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SET_PARTY_PATH",selectedParty,path.getId(),0,minecraft.player.blockPosition()))).bounds(x+i*104,y+70,100,18).build();choose.active=!selectedParty.isEmpty()&&selectedPath!=path;addRenderableWidget(choose);}
    }
    private void initAllianceTab(int x,int y,DiplomateWorldData data){AlliancePathSystem paths=data.getAlliancePaths();AlliancePathSystem.Path[] courses=AlliancePathSystem.Path.values();boolean member=paths.getMembership().isPresent();for(int i=0;i<courses.length;i++){AlliancePathSystem.Path path=courses[i];Button choose=Button.builder(Component.translatable(path.getTranslationKey()),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SET_COUNTRY_PATH",path.getId(),"",0,minecraft.player.blockPosition()))).bounds(x+i*104,y,100,20).build();choose.active=!member&&paths.getSelectedCourse()!=path;addRenderableWidget(choose);}
        AlliancePathSystem.Path selected=paths.getSelectedCourse();if(selected!=AlliancePathSystem.Path.INDEPENDENT&&!member){int row=0;for(AlliancePathSystem.Decision decision:AlliancePathSystem.Decision.values()){if(decision.getPath()!=selected)continue;String key="button.diplomatecraft.integration.decision."+decision.name().toLowerCase(Locale.ROOT);Button take=Button.builder(Component.translatable(key),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("TAKE_INTEGRATION_DECISION",decision.name(),"",0,minecraft.player.blockPosition()))).bounds(x,y+88+row*20,270,18).build();take.active=paths.canTakeDecision(decision);addRenderableWidget(take);row++;}}
    }
    private void initCoalitionsTab(int x,int y,DiplomateWorldData data){inputTitleBox=new EditBox(font,x,y,170,18,Component.translatable("gui.diplomatecraft.coalition.name_hint"));inputTitleBox.setHint(Component.translatable("gui.diplomatecraft.coalition.name_hint"));addRenderableWidget(inputTitleBox);addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.create_coalition"),b->{String name=inputTitleBox.getValue().trim();if(!name.isEmpty())ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("CREATE_COALITION",name,data.getPolitics().getRulingPartyName(),0,minecraft.player.blockPosition()));}).bounds(x+176,y,130,18).build());List<PoliticsSystem.Coalition> coalitions=data.getPolitics().getCoalitions();int row=y+28;for(int i=0;i<Math.min(4,coalitions.size());i++){PoliticsSystem.Coalition c=coalitions.get(i);addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.make_ruling_coalition",c.name),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("SWITCH_RULING_COALITION",c.id.toString(),"",0,minecraft.player.blockPosition()))).bounds(x,row,210,18).build());row+=22;}}
    private void initPoliticalGamesTab(int x,int y,DiplomateWorldData data){int panelWidth=Math.max(1,Math.min(250,width-x-8));addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.start_political_game"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("START_POLITICAL_GAME","","",12,minecraft.player.blockPosition()))).bounds(x,y,panelWidth,20).build());int size=data.getPoliticalGames().getCharacters().size();if(size>0){int pages=(size+5)/6;characterPage=Math.floorMod(characterPage,pages);addRenderableWidget(Button.builder(Component.translatable("gui.diplomatecraft.portrait.page",characterPage+1,pages),b->{characterPage=(characterPage+1)%pages;init();}).bounds(x,y+24,Math.min(100,panelWidth),20).build());}}
    private void initMinistersTab(int x, int y, DiplomateWorldData data) {
        CabinetSystem cabinet = data.getCabinet();
        CabinetSystem.Role[] roles = CabinetSystem.Role.values();
        CabinetSystem.Role role = roles[Math.floorMod(selectedRoleIndex, roles.length)];
        List<CabinetSystem.Candidate> candidates = cabinet.getCandidates(role);
        int panelWidth = Math.max(1, Math.min(250, width - x - 8));
        addRenderableWidget(Button.builder(Component.translatable("gui.diplomatecraft.cabinet.select_role",
                Component.translatable("cabinet.role." + role.id())), b -> {
            selectedRoleIndex = (selectedRoleIndex + 1) % roles.length;
            selectedCandidateIndex = 0;
            init();
        }).bounds(x, y, panelWidth, 20).build());
        if (!candidates.isEmpty()) {
            selectedCandidateIndex = Math.floorMod(selectedCandidateIndex, candidates.size());
            CabinetSystem.Candidate candidate = candidates.get(selectedCandidateIndex);
            addRenderableWidget(Button.builder(Component.translatable("gui.diplomatecraft.cabinet.candidate", candidate.name),
                    b -> { selectedCandidateIndex = (selectedCandidateIndex + 1) % candidates.size(); init(); })
                    .bounds(x, y + 42, panelWidth, 20).build());
            String action = role.isPrimeMinister() ? "PROPOSE_PRIME_MINISTER" : "APPOINT_MINISTER";
            String label = role.isPrimeMinister() ? "gui.diplomatecraft.cabinet.propose" : "gui.diplomatecraft.cabinet.appoint";
            Button appoint = Button.builder(Component.translatable(label, candidate.name), b ->
                    ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket(action,
                            role.isPrimeMinister() ? candidate.id.toString() : role.name(),
                            role.isPrimeMinister() ? "" : candidate.id.toString(), 0, minecraft.player.blockPosition())))
                    .bounds(x, y + 145, panelWidth, 18).build();
            appoint.active = cabinet.getPoliticalPoints() >= (role.isPrimeMinister() ? CabinetSystem.PRIME_MINISTER_COST : CabinetSystem.MINISTER_COST);
            addRenderableWidget(appoint);
        }
        if (cabinet.getPendingPrimeMinister() != null) {
            for (int i = 0; i < 2; i++) {
                boolean approve = i == 0;
                addRenderableWidget(Button.builder(Component.translatable(approve ? "gui.diplomatecraft.cabinet.approve" : "gui.diplomatecraft.cabinet.reject"), b ->
                        ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("VOTE_PRIME_MINISTER", Boolean.toString(approve), "", 0, minecraft.player.blockPosition())))
                        .bounds(x + i * (panelWidth / 2 + 2), y + 186, panelWidth / 2 - 2, 18).build());
            }
        }
    }
    @Override public void tick(){super.tick();if((currentSection==Section.MINISTERS||currentSection==Section.POLITICAL_GAMES)&&displayedData!=ClientWorldV11Cache.getData())init();}
    private void initRatingsTab(int x,int y,DiplomateWorldData data){addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.start_rally"),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("START_RALLY","rally.diplomatecraft.default_reason","",0,minecraft.player.blockPosition()))).bounds(x,y,200,20).build());}
    private void initFlagsTab(int x,int y){List<String> flags=FlagManager.getAllFlags();addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.refresh_flags"),b->{ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("REFRESH_FLAGS","","",0,minecraft.player.blockPosition()));FlagManager.reloadCustomFlags();init();}).bounds(x,y,180,20).build());if(!flags.isEmpty())addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.next_flag",flags.get(selectedFlagIndex%flags.size())),b->{selectedFlagIndex=(selectedFlagIndex+1)%flags.size();init();}).bounds(x,y+26,250,20).build());}
    private void initSettlementsTab(int x,int y,DiplomateWorldData data){inputTitleBox=new EditBox(font,x,y,150,18,Component.translatable("gui.diplomatecraft.settlement.name_hint"));inputTitleBox.setHint(Component.translatable("gui.diplomatecraft.settlement.name_hint"));addRenderableWidget(inputTitleBox);addRenderableWidget(Button.builder(Component.translatable("button.diplomatecraft.register_city"),b->{String name=inputTitleBox.getValue().trim();if(!name.isEmpty()&&minecraft.player!=null)ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("REGISTER_SETTLEMENT",name,SettlementAndEconomySystem.SettlementType.CITY.name(),0,minecraft.player.blockPosition()));}).bounds(x+156,y,115,18).build());List<SettlementAndEconomySystem.Settlement> settlements=data.getSettlementsAndEconomy().getSettlements();int row=y+28;for(int i=0;i<Math.min(4,settlements.size());i++){SettlementAndEconomySystem.Settlement settlement=settlements.get(i);Button cap=Button.builder(Component.translatable("button.diplomatecraft.make_capital",settlement.name),b->ModNetworkV11.sendToServer(new ModNetworkV11.ActionPacket("MAKE_CAPITAL",settlement.id.toString(),"",0,settlement.centerPos))).bounds(x,row,220,18).build();cap.active=settlement.type!=SettlementAndEconomySystem.SettlementType.CAPITAL;addRenderableWidget(cap);row+=22;}}
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawString(font, title, 12, 8, 0xFFFFFF, false);
        DiplomateWorldData data = ClientWorldV11Cache.getData();
        int x = 136;
        int y = 18;
        switch (currentSection) {
            case ELECTIONS -> {
                String president = data.getElections().getCurrentPresidentName();
                String pm = data.getElections().getCurrentPrimeMinisterName();
                g.drawString(font, font.plainSubstrByWidth(Component.translatable("info.diplomatecraft.president",
                        president.isEmpty() ? "-" : president).getString(), 156), x, y, 0xE0E0E0, false);
                g.drawString(font, font.plainSubstrByWidth(Component.translatable("info.diplomatecraft.pm",
                        pm.isEmpty() ? "-" : pm).getString(), Math.max(60, width - x - 168)), x + 160, y, 0xE0E0E0, false);
            }
            case BILLS -> {
                g.drawString(font, Component.translatable("info.diplomatecraft.enacted_count",
                        data.getLegislation().getEnactedLaws().size()), x, y, 0xA8F0A8, false);
                List<LegislationSystem.Bill> bills = data.getLegislation().getBills();
                for (int i = 0; i < Math.min(4, bills.size()); i++) {
                    LegislationSystem.Bill bill = bills.get(i);
                    String line = bill.title + " (" + bill.votesFor + "/" + bill.votesAgainst + "/" + bill.votesAbstain + ")";
                    g.drawString(font, font.plainSubstrByWidth(line, Math.max(0, width - x - 8)),
                            x, y + 51 + i * 32, 0xFFFFFF, false);
                }
            }
            case PARTIES -> {
                String ruling = data.getPolitics().getRulingPartyName();
                Ideology ideology = data.getPolitics().getPartyIdeology(ruling);
                g.drawString(font, Component.translatable("info.diplomatecraft.party_ideology",
                        ruling.isEmpty() ? "-" : ruling, Component.translatable(ideology.getTranslationKey())),
                        x, y, 0xE0E0E0, false);
                drawPartyEmblems(g, data, x, y + 104);
            }
            case COALITIONS -> {
                String ruling = data.getPolitics().getRulingCoalition().map(c -> c.name).orElse("-");
                g.drawString(font, Component.translatable("info.diplomatecraft.ruling_coalition", ruling),
                        x, y, 0xE0E0E0, false);
            }
            case POLITICAL_GAMES -> {
                List<PoliticalGamesSystem.PoliticalCharacter> chars = data.getPoliticalGames().getCharacters();
                int row = y + 60;
                int start = Math.min(characterPage * 6, chars.size());
                for (int i = start; i < Math.min(start + 6, chars.size()); i++) {
                    PoliticalGamesSystem.PoliticalCharacter character = chars.get(i);
                    drawPortrait(g, character.portrait, x, row, 15, 20);
                    String label = Component.translatable("info.diplomatecraft.character_line",
                            character.getFullName(),
                            Component.translatable(character.nationality.getTranslationKey()),
                            Component.translatable(character.ideology.getTranslationKey())).getString();
                    g.drawString(font, font.plainSubstrByWidth(label, Math.max(0, width - x - 19)),
                            x + 19, row + 5, 0xFFFFFF, false);
                    row += 24;
                }
            }
            case RATINGS -> {
                String ruling = data.getPolitics().getRulingPartyName();
                g.drawString(font, Component.translatable("info.diplomatecraft.ratings_summary",
                        data.getPolitics().getPartyRating(ruling), data.getPolitics().getPublicUnrest(),
                        String.format(Locale.US, "%.1f", data.getSettlementsAndEconomy().getGdp()),
                        data.getSettlementsAndEconomy().getEconomyHealth()), x, y, 0xFFFFFF, false);
            }
            case FLAGS -> g.drawString(font,
                    Component.translatable("info.diplomatecraft.custom_flags_dir",
                            FlagManager.getCustomFlagsDirectory().toString()),
                    x, y + 54, 0xCCCCCC, false);
            case SETTLEMENTS -> g.drawString(font,
                    Component.translatable("info.diplomatecraft.economy_line",
                            String.format(Locale.US, "%.1f", data.getSettlementsAndEconomy().getGdp()),
                            data.getSettlementsAndEconomy().getEconomyHealth()), x, y, 0xFFFFFF, false);
            case ALLIANCES -> renderAllianceStatus(g, data, x, y);
            case MINISTERS -> renderMinisters(g, data, x, y + 10);
        }
        super.render(g, mx, my, pt);
    }

    private void renderMinisters(GuiGraphics g, DiplomateWorldData data, int x, int y) {
            CabinetSystem cabinet = data.getCabinet();
            CabinetSystem.Role[] roles = CabinetSystem.Role.values();
            CabinetSystem.Role role = roles[Math.floorMod(selectedRoleIndex, roles.length)];
            CabinetSystem.Candidate minister = cabinet.getMinister(role);
            g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.points", cabinet.getPoliticalPoints()), x, y - 10, 0xFFFFFF, false);
            if (minister != null) drawPortrait(g, minister.portrait, x, y + 20, 15, 20);
            g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.current", minister == null ? "-" : minister.name), x + 19, y + 23, 0xE0E0E0, false);
            List<CabinetSystem.Candidate> candidates = cabinet.getCandidates(role);
            if (!candidates.isEmpty()) {
                CabinetSystem.Candidate candidate = candidates.get(Math.floorMod(selectedCandidateIndex, candidates.size()));
                drawPortrait(g, candidate.portrait, x, y + 66, 48, 64);
                g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.competence", candidate.competence), x + 52, y + 68, 0xFFFFFF, false);
                g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.integrity", candidate.integrity), x + 52, y + 80, 0xFFFFFF, false);
                g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.loyalty", candidate.loyalty), x + 52, y + 92, 0xFFFFFF, false);
            }
            if (cabinet.getPendingPrimeMinister() != null) {
                String pending = cabinet.getCandidates(CabinetSystem.Role.PRIME_MINISTER).stream()
                        .filter(c -> c.id.equals(cabinet.getPendingPrimeMinister()))
                        .map(c -> c.name).findFirst().orElse("-");
                g.drawString(font, Component.translatable("gui.diplomatecraft.cabinet.pm_vote", pending), x, y + 168, 0xFFFFFF, false);
            }
        }

        private void drawPortrait(GuiGraphics g, String portrait, int x, int y, int width, int height) {
            ResourceLocation texture = new ResourceLocation("diplomatecraft", "textures/gui/portraits/" + portrait + ".png");
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(width / 600.0F, height / 800.0F, 1.0F);
            g.blit(texture, 0, 0, 0, 0, 600, 800, 600, 800);
            g.pose().popPose();
        }

    private void renderAllianceStatus(GuiGraphics g, DiplomateWorldData data, int x, int y) {
        AlliancePathSystem paths = data.getAlliancePaths();
        AlliancePathSystem.Path selected = paths.getSelectedCourse();
        g.drawString(font, Component.translatable("info.diplomatecraft.integration.current",
                Component.translatable(selected.getTranslationKey())), x, y, 0xFFFFFF, false);
        paths.getMembership().ifPresent(member -> g.drawString(font,
                Component.translatable("info.diplomatecraft.integration.member",
                        Component.translatable(member.getTranslationKey())), x, y + 14, 0xA8F0A8, false));

        drawProgressBar(g, Component.translatable("info.diplomatecraft.integration.eu_progress",
                paths.getEuProgress()), paths.getEuProgress(), x, y + 30, 0xFF61A7E8);
        drawProgressBar(g, Component.translatable("info.diplomatecraft.integration.eaeu_progress",
                paths.getEaeuProgress()), paths.getEaeuProgress(), x, y + 54, 0xFFE8A640);
        if (selected == AlliancePathSystem.Path.INDEPENDENT && paths.getMembership().isEmpty()) {
            g.drawString(font, Component.translatable("info.diplomatecraft.integration.independent"),
                    x, y + 78, 0xCCCCCC, false);
        }
    }

    private void drawProgressBar(GuiGraphics g, Component label, int progress, int x, int y, int color) {
        g.drawString(font, label, x, y, 0xE0E0E0, false);
        int barY = y + 10;
        int barWidth = 270;
        g.fill(x, barY, x + barWidth, barY + 7, 0xFF383838);
        g.fill(x, barY, x + barWidth * progress / 100, barY + 7, color);
    }

    private void drawPartyEmblems(GuiGraphics g, DiplomateWorldData data, int x, int y) {
        Map<String, Ideology> parties = new LinkedHashMap<>(data.getPolitics().getPartyIdeologies());
        String ruling = data.getPolitics().getRulingPartyName();
        if (!ruling.isBlank()) {
            parties.putIfAbsent(ruling, data.getPolitics().getPartyIdeology(ruling));
        }
        int row = y;
        for (Map.Entry<String, Ideology> entry : parties.entrySet()) {
            if (row + 12 > height - 8) {
                break;
            }
            Ideology ideology = entry.getValue();
            g.fill(x, row, x + 14, row + 12, ideology.getEmblemColor());
            g.drawCenteredString(font, ideology.getEmblemMark(), x + 7, row + 2, 0xFFFFFFFF);
            String path = Component.translatable(data.getAlliancePaths()
                    .getPartyCourse(entry.getKey()).getTranslationKey()).getString();
            String label = entry.getKey() + " — " + Component.translatable(ideology.getTranslationKey()).getString()
                    + " — " + path;
            g.drawString(font, font.plainSubstrByWidth(label, Math.max(0, width - x - 22)),
                    x + 19, row + 2, 0xFFE0E0E0, false);
            row += 15;
        }
    }
    @Override public boolean isPauseScreen(){return false;}
}

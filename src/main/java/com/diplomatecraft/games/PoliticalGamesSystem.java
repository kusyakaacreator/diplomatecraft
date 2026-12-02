package com.diplomatecraft.games;

import com.diplomatecraft.politics.Portraits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Generates culturally grounded fictional political characters and parties for political games. */
public class PoliticalGamesSystem {
    public static final int MIN_PARLIAMENT_SEATS = 120;
    public static final int MAX_PARLIAMENT_SEATS = 350;
    public enum PlayerRole { PRESIDENT, PRIME_MINISTER }
    public enum Gender { MALE, FEMALE }
    public enum Nationality {
        AMERICAN("american"), RUSSIAN("russian"), UKRAINIAN("ukrainian"), FRENCH("french"),
        SPANISH("spanish"), ITALIAN("italian"), PORTUGUESE("portuguese"), GERMAN("german");
        private final String id;
        Nationality(String id) { this.id = id; }
        public String getId() { return id; }
        public String getTranslationKey() { return "nationality.diplomatecraft." + id; }
    }

    public static class PoliticalCharacter {
        public final UUID id;
        public final String firstName, lastName, partyName, portrait;
        public final Gender gender;
        public final Nationality nationality;
        public final com.diplomatecraft.politics.Ideology ideology;
        public PoliticalCharacter(UUID id, String firstName, String lastName, Gender gender, Nationality nationality,
                                  String partyName, com.diplomatecraft.politics.Ideology ideology) {
            this(id, firstName, lastName, gender, nationality, partyName, ideology, "");
        }
        private PoliticalCharacter(UUID id, String firstName, String lastName, Gender gender, Nationality nationality,
                                   String partyName, com.diplomatecraft.politics.Ideology ideology, String portrait) {
            this.id=id; this.firstName=firstName; this.lastName=lastName; this.gender=gender;
            this.nationality=nationality; this.partyName=partyName; this.ideology=ideology;
            this.portrait=Portraits.restore(portrait,id,gender==Gender.FEMALE);
        }
        public String getFullName() { return firstName + " " + lastName; }
        public CompoundTag save() {
            CompoundTag tag=new CompoundTag(); tag.putUUID("Id",id); tag.putString("FirstName",firstName); tag.putString("LastName",lastName);
            tag.putString("Gender",gender.name()); tag.putString("Nationality",nationality.name()); tag.putString("Party",partyName); tag.putString("Ideology",ideology.name()); tag.putString("Portrait",portrait); return tag;
        }
        public static PoliticalCharacter load(CompoundTag tag) {
            Nationality nat; Gender gender;
            try { nat=Nationality.valueOf(tag.getString("Nationality")); } catch (IllegalArgumentException ex) { nat=Nationality.AMERICAN; }
            try { gender=Gender.valueOf(tag.getString("Gender")); } catch (IllegalArgumentException ex) { gender=Gender.MALE; }
            return new PoliticalCharacter(tag.hasUUID("Id")?tag.getUUID("Id"):UUID.randomUUID(),tag.getString("FirstName"),tag.getString("LastName"),gender,nat,tag.getString("Party"),com.diplomatecraft.politics.Ideology.fromId(tag.getString("Ideology")),tag.getString("Portrait"));
        }
    }

    private record Name(String first, String last) {}
    private record LocalePool(List<Name> men, List<Name> women, List<String> parties) {}
    private static final Map<Nationality, LocalePool> POOLS = buildPools();
    private boolean gameActive;
    private int parliamentSeats = 200;
    private PlayerRole playerRole = PlayerRole.PRESIDENT;
    private final List<PoliticalCharacter> characters = new ArrayList<>();
    private final Random random = new Random();

    public boolean isGameActive() { return gameActive; }
    public int getParliamentSeats() { return parliamentSeats; }
    public PlayerRole getPlayerRole() { return playerRole; }
    public List<PoliticalCharacter> getCharacters() { return Collections.unmodifiableList(characters); }
    public void configure(PlayerRole role, int seats) {
        playerRole = role == null ? PlayerRole.PRESIDENT : role;
        parliamentSeats = Math.max(MIN_PARLIAMENT_SEATS, Math.min(MAX_PARLIAMENT_SEATS, seats));
    }
    public void startConfiguredGame(List<String> parties) { startNewPoliticalGame(parliamentSeats, parties); }

    public void startNewPoliticalGame(int count, List<String> availableParties) {
        gameActive=true; characters.clear();
        int clampedCount=Math.max(MIN_PARLIAMENT_SEATS,Math.min(MAX_PARLIAMENT_SEATS,count));
        parliamentSeats=clampedCount;
        com.diplomatecraft.politics.Ideology[] ideologies=com.diplomatecraft.politics.Ideology.values();
        Nationality[] nationalities=Nationality.values();
        List<String> serverParties=availableParties==null?List.of():availableParties.stream().filter(s->s!=null&&!s.isBlank()).toList();
        for(int i=0;i<clampedCount;i++) {
            Nationality nat=nationalities[random.nextInt(nationalities.length)]; Gender gender=random.nextBoolean()?Gender.MALE:Gender.FEMALE;
            LocalePool pool=POOLS.get(nat); List<Name> names=gender==Gender.MALE?pool.men():pool.women(); Name name=names.get(random.nextInt(names.size()));
            String party=serverParties.size()>1?serverParties.get(random.nextInt(serverParties.size())):pool.parties().get(random.nextInt(pool.parties().size()));
            characters.add(new PoliticalCharacter(UUID.randomUUID(),name.first(),name.last(),gender,nat,party,ideologies[random.nextInt(ideologies.length)]));
        }
    }
    public void stopPoliticalGame(){gameActive=false; characters.clear();}
    public CompoundTag save(){CompoundTag tag=new CompoundTag();tag.putBoolean("Active",gameActive);tag.putInt("ParliamentSeats",parliamentSeats);tag.putString("PlayerRole",playerRole.name());ListTag list=new ListTag();for(PoliticalCharacter c:characters)list.add(c.save());tag.put("Characters",list);return tag;}
    public void load(CompoundTag tag){characters.clear();gameActive=tag.getBoolean("Active");parliamentSeats=Math.max(MIN_PARLIAMENT_SEATS,Math.min(MAX_PARLIAMENT_SEATS,tag.contains("ParliamentSeats")?tag.getInt("ParliamentSeats"):200));try{playerRole=PlayerRole.valueOf(tag.getString("PlayerRole"));}catch(IllegalArgumentException ex){playerRole=PlayerRole.PRESIDENT;}ListTag list=tag.getList("Characters",Tag.TAG_COMPOUND);for(int i=0;i<list.size();i++)characters.add(PoliticalCharacter.load(list.getCompound(i)));}

    private static Map<Nationality,LocalePool> buildPools(){Map<Nationality,LocalePool> map=new EnumMap<>(Nationality.class);
        map.put(Nationality.AMERICAN,pool("James Miller|William Carter|David Harris|Robert Clark|Michael Brooks|Daniel Reed","Mary Miller|Emily Walker|Sarah Thompson|Olivia Baker|Grace Mitchell|Samantha Brooks","Civic Renewal Party|Liberty and Progress|People's Union"));
        map.put(Nationality.RUSSIAN,pool("Александр Иванов|Дмитрий Смирнов|Максим Кузнецов|Илья Новиков|Михаил Фёдоров|Артём Соколов","Анна Петрова|Мария Волкова|Елена Морозова|София Орлова|Дарья Павлова|Виктория Лебедева","Союз граждан|Партия обновления|Народный выбор"));
        map.put(Nationality.UKRAINIAN,pool("Олександр Шевченко|Андрій Коваленко|Максим Бондаренко|Дмитро Кравченко|Богдан Олійник|Тарас Савченко","Анастасія Шевченко|Софія Коваленко|Вікторія Бондаренко|Марія Олійник|Ірина Петренко|Олена Мельник","Громадянський рух|Партія реформ|Союз громад"));
        map.put(Nationality.FRENCH,pool("Jean Martin|Pierre Bernard|Louis Dubois|Paul Thomas|Julien Durand|Antoine Moreau","Marie Martin|Camille Bernard|Jeanne Dubois|Louise Thomas|Chloé Petit|Amélie Roux","Union civique|Parti du renouveau|Alliance populaire"));
        map.put(Nationality.SPANISH,pool("Alejandro García|Carlos Martínez|Javier López|Diego Sánchez|Miguel Fernández|Pablo Navarro|Sergio Romero|Álvaro Torres","Lucía García|María Rodríguez|Carmen Martínez|Elena Sánchez|Sofía Fernández|Isabel Romero|Paula Navarro|Clara Torres","Unión Cívica|Partido del Progreso|Alianza Popular|Movimiento de Renovación"));
        map.put(Nationality.ITALIAN,pool("Alessandro Rossi|Lorenzo Romano|Matteo Ferrari|Luca Esposito|Andrea Ricci|Marco Conti|Francesco Moretti|Giovanni Costa","Giulia Rossi|Sofia Romano|Francesca Ferrari|Aurora Esposito|Chiara Ricci|Elena Conti|Alice Moretti|Giorgia Costa","Unione Civica|Partito del Progresso|Alleanza Popolare|Movimento Riformista"));
        map.put(Nationality.PORTUGUESE,pool("João Silva|Tiago Santos|Miguel Ferreira|Martim Costa|Diogo Pereira|Rafael Oliveira|André Rodrigues|Francisco Martins","Maria Silva|Inês Santos|Matilde Ferreira|Leonor Costa|Beatriz Pereira|Carolina Oliveira|Mariana Rodrigues|Ana Martins","União Cívica|Partido do Progresso|Aliança Popular|Movimento de Renovação"));
        map.put(Nationality.GERMAN,pool("Alexander Müller|Leon Schneider|Paul Fischer|Lukas Weber|Felix Wagner|Jonas Becker|Max Hoffmann|Jakob Schäfer","Mia Müller|Emma Schneider|Hannah Fischer|Lena Weber|Clara Wagner|Sophie Becker|Anna Hoffmann|Laura Schäfer","Bürgerliche Union|Partei des Fortschritts|Volksallianz|Erneuerungsbewegung"));return map;}
    private static LocalePool pool(String men,String women,String parties){return new LocalePool(names(men),names(women),List.of(parties.split("\\|")));}
    private static List<Name> names(String data){List<Name> result=new ArrayList<>();for(String entry:data.split("\\|")){String[] parts=entry.split(" ",2);result.add(new Name(parts[0],parts[1]));}return List.copyOf(result);}
}

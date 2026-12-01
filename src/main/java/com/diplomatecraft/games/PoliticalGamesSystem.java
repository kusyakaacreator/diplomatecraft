package com.diplomatecraft.games;

import com.diplomatecraft.politics.Ideology;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.*;

public class PoliticalGamesSystem {

    public enum Gender {
        MALE, FEMALE
    }

    public enum Nationality {
        AMERICAN("american"),
        RUSSIAN("russian"),
        UKRAINIAN("ukrainian"),
        FRENCH("french");

        private final String id;

        Nationality(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }

        public String getTranslationKey() {
            return "nationality.diplomatecraft." + id;
        }
    }

    public static class PoliticalCharacter {
        public final UUID id;
        public final String firstName;
        public final String lastName;
        public final Gender gender;
        public final Nationality nationality;
        public final String partyName;
        public final Ideology ideology;

        public PoliticalCharacter(UUID id, String firstName, String lastName, Gender gender,
                                   Nationality nationality, String partyName, Ideology ideology) {
            this.id = id;
            this.firstName = firstName;
            this.lastName = lastName;
            this.gender = gender;
            this.nationality = nationality;
            this.partyName = partyName;
            this.ideology = ideology;
        }

        public String getFullName() {
            return firstName + " " + lastName;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", id);
            tag.putString("FirstName", firstName);
            tag.putString("LastName", lastName);
            tag.putString("Gender", gender.name());
            tag.putString("Nationality", nationality.name());
            tag.putString("Party", partyName);
            tag.putString("Ideology", ideology.name());
            return tag;
        }

        public static PoliticalCharacter load(CompoundTag tag) {
            return new PoliticalCharacter(
                    tag.getUUID("Id"),
                    tag.getString("FirstName"),
                    tag.getString("LastName"),
                    Gender.valueOf(tag.getString("Gender")),
                    Nationality.valueOf(tag.getString("Nationality")),
                    tag.getString("Party"),
                    Ideology.fromId(tag.getString("Ideology"))
            );
        }
    }

    private static final Map<Nationality, Map<Gender, List<String[]>>> NAME_POOLS = buildNamePools();

    private boolean gameActive = false;
    private final List<PoliticalCharacter> characters = new ArrayList<>();
    private final Random random = new Random();

    public boolean isGameActive() {
        return gameActive;
    }

    public List<PoliticalCharacter> getCharacters() {
        return Collections.unmodifiableList(characters);
    }

    public void startNewPoliticalGame(int count, List<String> availableParties) {
        this.gameActive = true;
        this.characters.clear();

        List<String> parties = (availableParties == null || availableParties.isEmpty())
                ? List.of("Civic Union", "National Bloc", "People's Front", "Reform Party")
                : availableParties;

        Ideology[] ideologies = Ideology.values();
        Nationality[] nationalities = Nationality.values();

        for (int i = 0; i < Math.max(1, count); i++) {
            Nationality nat = nationalities[random.nextInt(nationalities.length)];
            Gender gender = random.nextBoolean() ? Gender.MALE : Gender.FEMALE;
            List<String[]> pairs = NAME_POOLS.get(nat).get(gender);
            String[] chosen = pairs.get(random.nextInt(pairs.size()));

            String party = parties.get(random.nextInt(parties.size()));
            Ideology ideology = ideologies[random.nextInt(ideologies.length)];

            characters.add(new PoliticalCharacter(
                    UUID.randomUUID(),
                    chosen[0],
                    chosen[1],
                    gender,
                    nat,
                    party,
                    ideology
            ));
        }
    }

    public void stopPoliticalGame() {
        this.gameActive = false;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Active", gameActive);
        ListTag list = new ListTag();
        for (PoliticalCharacter c : characters) {
            list.add(c.save());
        }
        tag.put("Characters", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        characters.clear();
        gameActive = tag.getBoolean("Active");
        ListTag list = tag.getList("Characters", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            characters.add(PoliticalCharacter.load(list.getCompound(i)));
        }
    }

    private static Map<Nationality, Map<Gender, List<String[]>>> buildNamePools() {
        Map<Nationality, Map<Gender, List<String[]>>> map = new EnumMap<>(Nationality.class);

        // AMERICAN (30 Male + 30 Female)
        map.put(Nationality.AMERICAN, Map.of(
                Gender.MALE, List.of(
                        p("James", "Miller"), p("William", "Anderson"), p("Michael", "Thompson"),
                        p("David", "Harris"), p("John", "Clark"), p("Robert", "Lewis"),
                        p("Joseph", "Robinson"), p("Daniel", "Walker"), p("Matthew", "Young"),
                        p("Anthony", "King"), p("Mark", "Wright"), p("Steven", "Hill"),
                        p("Paul", "Scott"), p("Andrew", "Green"), p("Joshua", "Adams"),
                        p("Kenneth", "Baker"), p("Kevin", "Nelson"), p("Brian", "Carter"),
                        p("George", "Mitchell"), p("Timothy", "Roberts"), p("Ronald", "Turner"),
                        p("Edward", "Phillips"), p("Jason", "Campbell"), p("Jeffrey", "Parker"),
                        p("Ryan", "Evans"), p("Jacob", "Edwards"), p("Gary", "Collins"),
                        p("Nicholas", "Stewart"), p("Eric", "Morris"), p("Jonathan", "Rogers")
                ),
                Gender.FEMALE, List.of(
                        p("Mary", "Miller"), p("Patricia", "Anderson"), p("Jennifer", "Thompson"),
                        p("Linda", "Harris"), p("Elizabeth", "Clark"), p("Barbara", "Lewis"),
                        p("Susan", "Robinson"), p("Jessica", "Walker"), p("Sarah", "Young"),
                        p("Karen", "King"), p("Nancy", "Wright"), p("Lisa", "Hill"),
                        p("Betty", "Scott"), p("Margaret", "Green"), p("Sandra", "Adams"),
                        p("Ashley", "Baker"), p("Kimberly", "Nelson"), p("Emily", "Carter"),
                        p("Donna", "Mitchell"), p("Michelle", "Roberts"), p("Carol", "Turner"),
                        p("Amanda", "Phillips"), p("Melissa", "Campbell"), p("Deborah", "Parker"),
                        p("Stephanie", "Evans"), p("Rebecca", "Edwards"), p("Sharon", "Collins"),
                        p("Laura", "Stewart"), p("Cynthia", "Morris"), p("Kathleen", "Rogers")
                )
        ));

        // RUSSIAN (30 Male + 30 Female)
        map.put(Nationality.RUSSIAN, Map.of(
                Gender.MALE, List.of(
                        p("Александр", "Иванов"), p("Дмитрий", "Смирнов"), p("Максим", "Кузнецов"),
                        p("Сергей", "Попов"), p("Андрей", "Васильев"), p("Алексей", "Петров"),
                        p("Артём", "Соколов"), p("Илья", "Михайлов"), p("Кирилл", "Новиков"),
                        p("Михаил", "Фёдоров"), p("Никита", "Морозов"), p("Егор", "Волков"),
                        p("Матвей", "Алексеев"), p("Владимир", "Лебедев"), p("Ярослав", "Семёнов"),
                        p("Денис", "Егоров"), p("Тимофей", "Павлов"), p("Павел", "Козлов"),
                        p("Роман", "Степанов"), p("Олег", "Николаев"), p("Игорь", "Орлов"),
                        p("Вадим", "Андреев"), p("Виктор", "Макаров"), p("Евгений", "Никитин"),
                        p("Григорий", "Захаров"), p("Антон", "Зайцев"), p("Николай", "Соловьёв"),
                        p("Пётр", "Борисов"), p("Константин", "Яковлев"), p("Артур", "Григорьев")
                ),
                Gender.FEMALE, List.of(
                        p("Анна", "Иванова"), p("Мария", "Смирнова"), p("Елена", "Кузнецова"),
                        p("Дарья", "Попова"), p("Алина", "Васильева"), p("Ирина", "Петрова"),
                        p("Екатерина", "Соколова"), p("Арина", "Михайлова"), p("Полина", "Новикова"),
                        p("Ольга", "Фёдорова"), p("Анастасия", "Морозова"), p("София", "Волкова"),
                        p("Виктория", "Алексеева"), p("Валерия", "Лебедева"), p("Ксения", "Семёнова"),
                        p("Юлия", "Егорова"), p("Вероника", "Павлова"), p("Варвара", "Козлова"),
                        p("Татьяна", "Степанова"), p("Наталья", "Николаева"), p("Светлана", "Орлова"),
                        p("Кристина", "Андреева"), p("Ульяна", "Макарова"), p("Маргарита", "Никитина"),
                        p("Диана", "Захарова"), p("Алиса", "Зайцева"), p("Елизавета", "Соловьёва"),
                        p("Надежда", "Борисова"), p("Любовь", "Яковлева"), p("Марина", "Григорьева")
                )
        ));

        // UKRAINIAN (30 Male + 30 Female)
        map.put(Nationality.UKRAINIAN, Map.of(
                Gender.MALE, List.of(
                        p("Олександр", "Шевченко"), p("Андрій", "Коваленко"), p("Максим", "Бондаренко"),
                        p("Артем", "Ткаченко"), p("Дмитро", "Кравченко"), p("Богдан", "Олійник"),
                        p("Владислав", "Шевчук"), p("Іван", "Поліщук"), p("Назар", "Козак"),
                        p("Тарас", "Савченко"), p("Роман", "Руденко"), p("Сергій", "Мороз"),
                        p("Володимир", "Лисенко"), p("Денис", "Петренко"), p("Марко", "Клименко"),
                        p("Олег", "Павленко"), p("Ярослав", "Мельник"), p("Віталій", "Кравчук"),
                        p("Юрій", "Гончаренко"), p("Михайло", "Самойленко"), p("Ігор", "Гаврилюк"),
                        p("Данило", "Романенко"), p("Вадим", "Литвиненко"), p("Євген", "Мазур"),
                        p("Степан", "Харченко"), p("Остап", "Білоус"), p("Гліб", "Коваль"),
                        p("Павло", "Сидоренко"), p("Василь", "Тимошенко"), p("Антон", "Федоренко")
                ),
                Gender.FEMALE, List.of(
                        p("Анастасія", "Шевченко"), p("Софія", "Коваленко"), p("Вікторія", "Бондаренко"),
                        p("Дарія", "Ткаченко"), p("Анна", "Кравченко"), p("Марія", "Олійник"),
                        p("Юлія", "Шевчук"), p("Вероніка", "Поліщук"), p("Олена", "Козак"),
                        p("Ірина", "Савченко"), p("Катерина", "Руденко"), p("Діана", "Мороз"),
                        p("Злата", "Лисенко"), p("Христина", "Петренко"), p("Оксана", "Клименко"),
                        p("Тетяна", "Павленко"), p("Наталія", "Мельник"), p("Мілана", "Кравчук"),
                        p("Аліна", "Гончаренко"), p("Уляна", "Самойленко"), p("Марта", "Гаврилюк"),
                        p("Єва", "Романенко"), p("Валерія", "Литвиненко"), p("Яна", "Мазур"),
                        p("Галина", "Харченко"), p("Світлана", "Білоус"), p("Людмила", "Коваль"),
                        p("Ольга", "Сидоренко"), p("Ілона", "Тимошенко"), p("Ксенія", "Федоренко")
                )
        ));

        // FRENCH (30 Male + 30 Female)
        map.put(Nationality.FRENCH, Map.of(
                Gender.MALE, List.of(
                        p("Jean", "Martin"), p("Pierre", "Bernard"), p("Louis", "Dubois"),
                        p("Paul", "Thomas"), p("Henri", "Robert"), p("Luc", "Richard"),
                        p("Marc", "Petit"), p("Julien", "Durand"), p("Nicolas", "Leroy"),
                        p("Antoine", "Moreau"), p("Thomas", "Simon"), p("Laurent", "Laurent"),
                        p("Philippe", "Lefebvre"), p("Michel", "Michel"), p("Olivier", "Garcia"),
                        p("David", "David"), p("Sebastien", "Bertrand"), p("Guillaume", "Roux"),
                        p("Alexandre", "Vincent"), p(" Maxime", "Fournier"), p("Vincent", "Morel"),
                        p("Matthieu", "Girard"), p("Benjamin", "Andre"), p("Cedric", "Lefevre"),
                        p("Fabien", "Mercier"), p("Romain", "Dupont"), p("Benoit", "Lambert"),
                        p("Jerome", "Bonnet"), p("Stephane", "Francois"), p("Remi", "Martinez")
                ),
                Gender.FEMALE, List.of(
                        p("Marie", "Martin"), p("Camille", "Bernard"), p("Jeanne", "Dubois"),
                        p("Louise", "Thomas"), p("Claire", "Robert"), p("Sophie", "Richard"),
                        p("Chloé", "Petit"), p("Alice", "Durand"), p("Léa", "Leroy"),
                        p("Manon", "Moreau"), p("Juliette", "Simon"), p("Céline", "Laurent"),
                        p("Émilie", "Lefebvre"), p("Sarah", "Michel"), p("Charlotte", "Garcia"),
                        p("Pauline", "David"), p("Margaux", "Bertrand"), p("Amélie", "Roux"),
                        p("Lucie", "Vincent"), p("Marine", "Fournier"), p("Élise", "Morel"),
                        p("Anaïs", "Girard"), p("Mathilde", "Andre"), p("Aurélie", "Lefevre"),
                        p("Laure", "Mercier"), p("Noémie", "Dupont"), p("Valérie", "Lambert"),
                        p("Audrey", "Bonnet"), p("Clémence", "Francois"), p("Zoé", "Martinez")
                )
        ));

        return map;
    }

    private static String[] p(String first, String last) {
        return new String[]{first.trim(), last.trim()};
    }
}
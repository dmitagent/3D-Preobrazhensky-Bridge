package com.example.data

import com.example.gl.BridgeDimensions
import com.example.gl.Vec3

data class BridgeHotspot(
    val id: String,
    val number: Int,
    val title: LocalizedText,
    val category: LocalizedText,
    val shortMetric: LocalizedText,
    val description: LocalizedText,
    val engineeringNotes: LocalizedText,
    val worldPos: Vec3,
    val focusTarget: Vec3,
    val focusDistance: Float,
    val focusAzimuthDeg: Float,
    val focusElevationDeg: Float,
)

data class BridgeSpecItem(
    val label: LocalizedText,
    val value: LocalizedText,
    val detail: LocalizedText,
)

data class TimelineMilestone(
    val year: LocalizedText,
    val title: LocalizedText,
    val summary: LocalizedText,
    val highlight: Boolean = false,
)

data class HistoricalFactItem(
    val title: LocalizedText,
    val detail: LocalizedText,
)

object BridgeKnowledge {

    val hotspots: List<BridgeHotspot> = listOf(
        BridgeHotspot(
            id = "main_arch",
            number = 1,
            title = LocalizedText("Железобетонная арка", "Reinforced-Concrete Arch"),
            category = LocalizedText("Несущая система", "Primary Structure"),
            shortMetric = LocalizedText("~150 м пролёт", "~150 m span"),
            description = LocalizedText(
                "Четырёхпролётная параболическая арка из монолитного железобетона. Две параллельные арки шириной около 2 м соединены поперечными диафрагмами для пространственной жёсткости.",
                "A four-span parabolic arch built from monolithic reinforced concrete. Twin parallel arch ribs (~2 m wide) are braced by transverse diaphragms for spatial rigidity.",
            ),
            engineeringNotes = LocalizedText(
                "Основная нагрузка передаётся через сжатие по кривой оси арки прямо в скальные опоры. Максимальные усилия возникают в пятах (основании) арки и при прохождении тяжёлого поезда через ключ.",
                "Primary loads flow in compression along the parabolic axis directly into bedrock piers. Peak forces concentrate at the springing joints and beneath a heavy passing train.",
            ),
            worldPos = Vec3(-58f, BridgeDimensions.ARCH_CROWN_INTRADOS_Y + 0.5f, BridgeDimensions.RIB_Z_OFFSET + 2.5f),
            focusTarget = Vec3(-58f, 22f, 0f),
            focusDistance = 128f,
            focusAzimuthDeg = 22f,
            focusElevationDeg = 8f,
        ),
        BridgeHotspot(
            id = "railway_deck",
            number = 2,
            title = LocalizedText("Верхний ярус — Ж/Д путь", "Upper Deck — Railway"),
            category = LocalizedText("Транспортный ярус", "Traffic Tier"),
            shortMetric = LocalizedText("+51 м над водой", "+51 m above water"),
            description = LocalizedText(
                "Двухпутная электрифицированная железнодорожная магистраль проходит по верхнему коробчатому пролётному строению, опирающемуся на ряд стройных надарочных колонн.",
                "A double-track electrified railway runs atop the upper box-girder deck, carried by rhythmic slender open-spandrel concrete columns.",
            ),
            engineeringNotes = LocalizedText(
                "Постоянная контактная сеть на стальных П-образных порталах питает пассажирские и грузовые составы, следующие между левым и правым берегами Запорожья через Хортицу.",
                "Overhead catenary wiring on steel portal frames powers passenger and freight trains linking Zaporizhzhia's left and right banks via Khortytsia Island.",
            ),
            worldPos = Vec3(58f, BridgeDimensions.RAIL_BED_Y + 3.8f, 0f),
            focusTarget = Vec3(58f, 49f, 0f),
            focusDistance = 88f,
            focusAzimuthDeg = 32f,
            focusElevationDeg = 15f,
        ),
        BridgeHotspot(
            id = "road_deck",
            number = 3,
            title = LocalizedText("Нижний ярус — Автодорога", "Lower Deck — Highway"),
            category = LocalizedText("Транспортный ярус", "Traffic Tier"),
            shortMetric = LocalizedText("8 м + тротуары", "8 m + sidewalks"),
            description = LocalizedText(
                "Проезжая часть шириной около 8 метров (по одной полосе в каждом направлении) и консольные пешеходные тротуары по 2,2 м с чугунным ограждением и классическими фонарями.",
                "An 8-meter roadway (one lane per direction) flanked by cantilevered 2.2 m pedestrian sidewalks with cast-iron balustrades and classic street lamps.",
            ),
            engineeringNotes = LocalizedText(
                "Расчётная нагрузка автопроезда при проектировании составляла 80 тонн. Нижний ярус проходит сквозь арочные порталы в массивных опорах.",
                "Original 1952 road design load was 80 metric tons. The lower deck threads cleanly through arched portals inside the monumental piers.",
            ),
            worldPos = Vec3(0f, BridgeDimensions.ROAD_SURFACE_Y + 2.2f, BridgeDimensions.SIDEWALK_OUTER_HALF_Z),
            focusTarget = Vec3(0f, 39f, 0f),
            focusDistance = 68f,
            focusAzimuthDeg = 58f,
            focusElevationDeg = 10f,
        ),
        BridgeHotspot(
            id = "river_pier",
            number = 4,
            title = LocalizedText("Русловая опора с ледорезом", "River Pier & Cutwater"),
            category = LocalizedText("Фундамент", "Foundation"),
            shortMetric = LocalizedText("Скальное основание", "Granite bedrock"),
            description = LocalizedText(
                "Массивная монолитная опора, облицованная гранитом в зоне переменного уровня воды. Заострённые ледорезы рассекают весенний лёд и уменьшают лобовое сопротивление течению Днепра.",
                "Massive monolithic concrete pier clad in granite near the waterline. Pointed hydrodynamic cutwaters break spring ice floes and streamline Dnieper currents.",
            ),
            engineeringNotes = LocalizedText(
                "Воспринимает колоссальный распор от двух соседних железобетонных арок одновременно, передавая вертикальные и горизонтальные силы на донный гранит.",
                "Balances immense lateral thrust from two adjacent concrete arches simultaneously, anchoring vertical and horizontal loads into the riverbed granite.",
            ),
            worldPos = Vec3(116f, 11.0f, BridgeDimensions.PIER_CUTWATER_HALF_Z - 1f),
            focusTarget = Vec3(116f, 14f, 0f),
            focusDistance = 92f,
            focusAzimuthDeg = 28f,
            focusElevationDeg = 12f,
        ),
        BridgeHotspot(
            id = "khortytsia_cliff",
            number = 5,
            title = LocalizedText("Гранитные скалы Хортицы", "Khortytsia Granite Cliffs"),
            category = LocalizedText("Природный рельеф", "Landscape"),
            shortMetric = LocalizedText("остров Хортица", "Khortytsia Island"),
            description = LocalizedText(
                "Западный береговой устой врезан в крутые докембрийские граниты крупнейшего острова Днепра — Хортицы. Архитекторы Б. Надёжин и М. Васнин вписали арки прямо в рельеф скал.",
                "The west abutment anchors into steep Precambrian granite bluffs of Khortytsia — the largest island on the Dnieper. Architects B. Nadezhdin and M. Vasnin harmonized the arches with the cliffs.",
            ),
            engineeringNotes = LocalizedText(
                "Высота скального обрыва позволяет вывести оба транспортных яруса напрямую на плато острова без длинных земляных насыпей.",
                "The natural bluff elevation lets both rail and road tiers enter the island plateau directly without excessively long embankments.",
            ),
            worldPos = Vec3(-278f, 34f, 16f),
            focusTarget = Vec3(-248f, 30f, 0f),
            focusDistance = 165f,
            focusAzimuthDeg = 42f,
            focusElevationDeg = 16f,
        ),
        BridgeHotspot(
            id = "viaduct",
            number = 6,
            title = LocalizedText("Подходная эстакада", "Approach Viaduct"),
            category = LocalizedText("Береговая часть", "Abutment"),
            shortMetric = LocalizedText("Арочные устои", "Arched abutments"),
            description = LocalizedText(
                "Малые полуциркульные железобетонные арки плавно переводят нагрузку от береговой насыпи к основным русловым пролётам и завершаются декоративными обелисками.",
                "Smaller semicircular concrete viaduct arches transition loads smoothly from the shore embankment into the main river spans, crowned by classic obelisk pedestals.",
            ),
            engineeringNotes = LocalizedText(
                "Симметричная композиция подходных эстакад подчёркивает монументальный послевоенный неоклассический стиль комплекса.",
                "The symmetrical approach viaducts reinforce the monumental postwar neoclassical silhouette of the bridge complex.",
            ),
            worldPos = Vec3(264f, 36f, 8f),
            focusTarget = Vec3(248f, 34f, 0f),
            focusDistance = 135f,
            focusAzimuthDeg = -34f,
            focusElevationDeg = 14f,
        ),
        BridgeHotspot(
            id = "catenary",
            number = 7,
            title = LocalizedText("Контактная сеть", "Overhead Catenary"),
            category = LocalizedText("Электрификация", "Electrification"),
            shortMetric = LocalizedText("Порталы каждые 38 м", "Portals every 38 m"),
            description = LocalizedText(
                "Стальные П-образные опоры несут контактный провод и несущий трос для двух железнодорожных путей. В ночное время прожекторы на порталах подсвечивают верхний ярус.",
                "Steel H-frame portals suspend contact wires and messenger cables for both tracks. At night, floodlights on the portals softly illuminate the upper deck.",
            ),
            engineeringNotes = LocalizedText(
                "Изящный профиль стальных порталов выбран так, чтобы не перегружать визуально лёгкий силуэт бетонных арок на фоне неба.",
                "The slender steel portal profile preserves the airy visual elegance of the monumental concrete arches against the sky.",
            ),
            worldPos = Vec3(-174f, BridgeDimensions.CATENARY_PORTAL_TOP_Y, 0f),
            focusTarget = Vec3(-174f, 52f, 0f),
            focusDistance = 76f,
            focusAzimuthDeg = -18f,
            focusElevationDeg = 18f,
        ),
    )

    val specifications: List<BridgeSpecItem> = listOf(
        BridgeSpecItem(
            LocalizedText("Полная длина", "Total length"),
            LocalizedText("≈ 560 м", "~560 m"),
            LocalizedText("Русловой участок через Новый Днепр", "Main channel crossing over New Dnieper"),
        ),
        BridgeSpecItem(
            LocalizedText("Высота конструкции", "Height above water"),
            LocalizedText("≈ 54 м", "~54 m"),
            LocalizedText("От зеркала воды до верхнего яруса", "Water surface to upper railway structure"),
        ),
        BridgeSpecItem(
            LocalizedText("Число арочных пролётов", "Number of arches"),
            LocalizedText("4 арки", "4 arches"),
            LocalizedText("Параболическая двухрёберная схема", "Parabolic twin-rib concrete system"),
        ),
        BridgeSpecItem(
            LocalizedText("Главные пролёты", "Main spans"),
            LocalizedText("до ~150 м", "up to ~150 m"),
            LocalizedText("Проектные оси арок 147–151 м", "Design arch centers 147–151 m"),
        ),
        BridgeSpecItem(
            LocalizedText("Материал", "Material"),
            LocalizedText("Железобетон", "Reinforced concrete"),
            LocalizedText("Монолитный и сборный, 1949–1952 гг.", "Monolithic & precast, 1949–1952"),
        ),
        BridgeSpecItem(
            LocalizedText("Верхний ярус", "Upper deck"),
            LocalizedText("Ж/Д (2 пути)", "Double-track rail"),
            LocalizedText("Электрифицированная магистраль", "Electrified railway corridor"),
        ),
        BridgeSpecItem(
            LocalizedText("Нижний ярус", "Lower deck"),
            LocalizedText("Авто + пеш.", "Road + sidewalks"),
            LocalizedText("8 м проезд + 2 тротуара по 2,2 м", "8 m carriageway + two 2.2 m walkways"),
        ),
        BridgeSpecItem(
            LocalizedText("Ширина рёбер арки", "Arch rib width"),
            LocalizedText("≈ 2,0 м", "~2.0 m"),
            LocalizedText("Поперечное сечение несущих рёбер", "Cross-section of each structural rib"),
        ),
        BridgeSpecItem(
            LocalizedText("Расчётная нагрузка", "Design road load"),
            LocalizedText("80 тонн", "80 metric tons"),
            LocalizedText("Норматив для автотранспорта (1952 г.)", "Original 1952 highway standard"),
        ),
        BridgeSpecItem(
            LocalizedText("Годы постройки", "Construction years"),
            LocalizedText("1949–1952", "1949–1952"),
            LocalizedText("Открыт 31 декабря 1952 года", "Opened December 31, 1952"),
        ),
    )

    val timeline: List<TimelineMilestone> = listOf(
        TimelineMilestone(
            year = LocalizedText("1902–1908", "1902–1908"),
            title = LocalizedText("Предшественник: Кичкасский мост", "Predecessor: Kichkas Bridge"),
            summary = LocalizedText(
                "Первый постоянный стальной арочный мост через Днепр в районе Александровска (ныне Запорожье), спроектированный Л. Д. Проскуряковым. Он соединил рудники Криворожья с углём Донбасса и дал мощный толчок промышленности региона.",
                "The first permanent steel arch crossing over the Dnieper near Oleksandrivsk (modern Zaporizhzhia), engineered by L. D. Proskuryakov. It linked Kryvyi Rih iron ore with Donbas coal, fueling regional industrialization.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("1927–1931", "1927–1931"),
            title = LocalizedText("Стальные мосты Стрелецкого", "Streletsky Steel Bridges"),
            summary = LocalizedText(
                "Из-за подъёма воды при строительстве ДнепроГЭСа Кичкасский мост демонтировали. Ниже по течению через Хортицу возвели стальные двухъярусные мосты проф. Н. С. Стрелецкого (архитектор В. А. Веснин): три арки по 140 м через Новый Днепр и 224-метровую арку через Старый — крупнейшую в Европе на тот момент.",
                "Because the rising DniproHES reservoir would submerge Kichkas Bridge, it was dismantled in 1931. Downstream across Khortytsia, Prof. N. S. Streletsky and architect V. A. Vesnin erected monumental steel bridges: three 140 m arches over the New Dnieper and a 224 m arch over the Old Dnieper — Europe's longest at the time.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("1941–1943", "1941–1943"),
            title = LocalizedText("Разрушение в годы войны", "Wartime Destruction"),
            summary = LocalizedText(
                "В ходе Второй мировой войны переправы стали ключевой стратегической целью. После повреждений 1941 года и отступления немецких войск в 1943 году стальные пролёты были полностью разрушены; от грандиозных конструкций уцелели преимущественно массивные основания опор.",
                "During World War II the crossings became critical strategic arteries. Following damage in 1941 and the retreat of German forces in 1943, the steel spans were completely demolished, leaving mostly the massive pier foundations standing.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("Весна 1949", "Spring 1949"),
            title = LocalizedText("Смелый проект Б. Н. Преображенского", "B. N. Preobrazhensky's Bold Design"),
            summary = LocalizedText(
                "В послевоенной стране остро не хватало высокопрочной мостовой стали. Инженер «Трансмостпроекта» Борис Николаевич Преображенский предложил революционное решение — восстановить оба двухъярусных моста не из металла, а из монолитного и сборного железобетона.",
                "Facing a severe postwar shortage of structural steel, Transmostproekt engineer Borys Mykolayovych Preobrazhensky proposed a pioneering solution: rebuilding both double-deck bridges from monolithic and precast reinforced concrete instead of steel.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("1950–1951", "1950–1951"),
            title = LocalizedText("Гигантские деревянные кружала и кабель-краны", "Wooden Falsework & Cable Cranes"),
            summary = LocalizedText(
                "Многие зарубежные специалисты сомневались в реальности бетонирования столь длинных арок. Для их отливки соорудили огромные временные деревянные леса-кружала, опиравшиеся на дно Днепра, и применили мощные кабель-краны для послойной подачи бетона.",
                "Foreign experts initially doubted such massive concrete arches were achievable. Builders erected colossal temporary timber falsework (centring) resting on the riverbed and deployed heavy cable cranes to pour concrete in precision layers.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("31 дек 1952", "Dec 31, 1952"),
            title = LocalizedText("Торжественное открытие комплекса", "Grand Opening of the Complex"),
            summary = LocalizedText(
                "Завершилось строительство обоих мостов, названных в честь главного инженера: четырёхарочного через Новый Днепр (560 м, высота 54 м) и одноарочного через Старый Днепр (228 м — рекорд Украины того времени). Архитектурный облик создали Б. М. Надёжин и М. К. Васнин.",
                "Both bridges opened on New Year's Eve, named after their chief engineer: the 4-arch New Dnieper Bridge (560 m long, 54 m high) and the single-arch Old Dnieper Bridge (228 m — a record in Ukraine). Architectural styling was crafted by B. M. Nadezhdin and M. K. Vasnin.",
            ),
            highlight = true,
        ),
        TimelineMilestone(
            year = LocalizedText("1970–1990-е", "1970s–1990s"),
            title = LocalizedText("Рост нагрузок и транспортная роль", "Growing Traffic Demands"),
            summary = LocalizedText(
                "Десятилетиями мосты Преображенского оставались главной транспортной связкой между левым и правым берегами города. Реальная интенсивность и масса автотранспорта постепенно многократно превысили расчётные нормативы середины XX века.",
                "For decades the complex remained the vital everyday link uniting Zaporizhzhia's banks across Khortytsia. Modern vehicle traffic volumes and axle weights steadily grew far beyond the original 1950s design assumptions.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("2000-е — 2020-е", "2000s–2020s"),
            title = LocalizedText("Строительство «новых мостов»", "New Bypass Highway Bridges"),
            summary = LocalizedText(
                "Чтобы разгрузить исторические конструкции Преображенского, рядом начали возводить масштабный автомагистральный комплекс из эстакад, вантового моста через Старый Днепр и арочного моста через Новый Днепр.",
                "To relieve pressure on the historic Preobrazhensky spans, a modern parallel highway complex of viaducts — featuring a cable-stayed bridge over the Old Dnieper and an arch bridge over the New Dnieper — was constructed alongside.",
            ),
        ),
        TimelineMilestone(
            year = LocalizedText("Сегодня", "Today"),
            title = LocalizedText("Памятник градостроительства", "Heritage & City Symbol"),
            summary = LocalizedText(
                "Мосты Преображенского признаны памятником архитектуры и градостроительства. Несмотря на монументальность бетона, плавные линии четырёх парящих арок органично вписаны в скалистый пейзаж Хортицы и остаются главным символом Запорожья.",
                "Recognized as an architectural and urban-planning monument, the Preobrazhensky Bridges remain Zaporizhzhia's defining landmark. Their graceful soaring concrete arches blend seamlessly into the granite landscape of Khortytsia Island.",
            ),
        ),
    )

    val historicalFacts: List<HistoricalFactItem> = listOf(
        HistoricalFactItem(
            title = LocalizedText("Борис Преображенский (гл. инженер)", "Borys Preobrazhensky (Chief Engineer)"),
            detail = LocalizedText(
                "Руководитель проекта в «Трансмостпроекте», предложивший уникальную замену стальным фермам на монолитный железобетон в условиях послевоенного дефицита металла.",
                "Lead Transmostproekt engineer who pioneered replacing postwar-scarce steel spans with monolithic reinforced concrete on an unprecedented scale.",
            ),
        ),
        HistoricalFactItem(
            title = LocalizedText("Б. М. Надёжин и М. К. Васнин (архитекторы)", "B. M. Nadezhdin & M. K. Vasnin (Architects)"),
            detail = LocalizedText(
                "Авторы выразительного облика: ажурный ритм надарочных колонн, пилястры опор, классические обелиски на устоях и органичная связь со скалами Хортицы.",
                "Crafted the timeless neoclassical proportions: rhythmic open-spandrel colonnades, sculpted pier pilasters, abutment obelisks, and harmony with Khortytsia's granite cliffs.",
            ),
        ),
        HistoricalFactItem(
            title = LocalizedText("Технологический прорыв с кружалами", "Timber Falsework Engineering"),
            detail = LocalizedText(
                "Вместо дефицитной стали использовались грандиозные деревянные кружала — временные арочные мосты, служившие опалубкой при послойном бетонировании 150- и 228-метровых пролётов.",
                "Colossal temporary wooden falsework arches supported wet concrete during layered pours of the 150 m and 228 m spans — overcoming widespread skepticism of the era.",
            ),
        ),
        HistoricalFactItem(
            title = LocalizedText("Непрерывная работа в городе", "Continuous Civic Lifeline"),
            detail = LocalizedText(
                "Вся протяжённость комплексного перехода вместе с подходами и островом Хортица образует ключевую двухъярусную магистраль города — для железной дороги и автотранспорта.",
                "Together with approach viaducts and Khortytsia Island, the crossing forms a continuous two-level corridor carrying both electrified rail and urban road traffic.",
            ),
        ),
    )
}

package com.example.flowerymod;

public enum Ability {
    //        имя       способность                 перезарядка(тики)  квест                              цель
    AQUA("Aqua", "Нож", 10, "Съесть цветов", 25),
    SETH("Seth", "Книга правды", 2400, "Пройти блоков пешком", 3000),
    YELLOW("Yellow", "Пистолет справедливости", 400, "Использовать костной муки", 64),
    BLUE("Blue", "Балет мира", 1000, "Подобрать разных видов цветов", 8),
    GREEN("Green", "Лечение", 960, "Посадить цветов", 10),
    ORANGE("Orange", "Оранжевый кулак", 500, "Убить мобов", 30);

    public final String label;
    public final String title;
    public final int cooldown;
    public final String quest;
    public final int target;

    Ability(String label, String title, int cooldown, String quest, int target) {
        this.label = label;
        this.title = title;
        this.cooldown = cooldown;
        this.quest = quest;
        this.target = target;
    }
}

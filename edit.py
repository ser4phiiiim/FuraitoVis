import re
J='src/main/java/dev/furaito/'
def sub(f,a,b,n=1):
    s=open(f).read(); assert a in s,(f,a); open(f,'w').write(s.replace(a,b,n))
f=J+'Module.java'
s=open(f).read()
i=s.index('    HAT('); j=s.index('    ZOOM(')
s=s[:i]+s[j:]
open(f,'w').write(s)
sub(f,'KILL_EFFECT("Эффект убийства", Tab.VISUALS, true),','''KILL_EFFECT("Эффект убийства", Tab.VISUALS, true,
            new Setting("Вид", 0, "Взрыв", "Молния", "Душа", "Сердца")),''')
s=open(f).read()
i=s.index('            new Setting("Частицы", 0, "Светлячки"'); j=s.index('            new Setting("Количество"',i)
s=s[:i]+'            new Setting("Вид", 0, "Светлячки", "Лепестки", "Пепел", "Звёзды", "Сердца", "Пузыри", "Цвет клиента"),\n'+s[j:]
i=s.index('    FOG('); j=s.index('\n\n',i)
s=s[:j-len('),')]+'),\n            new Setting("Густота", 0, "Обычная", "Дымка", "Плотный", "Очень плотный")),'+s[j:]
open(f,'w').write(s)

sub(J+'Config.java','if (name.startsWith("opt."))','if (name.startsWith("opt.") || name.startsWith("cos."))')

f=J+'Effects.java'
s=open(f).read()
i=s.index('        if (Module.ATMOSPHERE.enabled) {'); j=s.index('        if (lastTarget != null) {',i)
s=s[:i]+'''        if (Module.ATMOSPHERE.enabled) {
            Sparks.atmosphere(pos, Module.ATMOSPHERE.setting(0), Module.ATMOSPHERE.setting(1));
        }

'''+s[j:]
i=s.index('        if (lastTarget != null) {',i-5); j=s.index('        if (Module.AUTO_SPRINT',i)
s=s[:i]+'''        if (lastTarget != null) {
            boolean dead = lastTarget.isDead() || lastTarget.deathTime > 0;
            if (dead) {
                if (Module.KILL_EFFECT.enabled) Sparks.kill(lastTarget.getEntityPos(), Module.KILL_EFFECT.setting(0));
                lastTarget = null;
            } else if (System.currentTimeMillis() - hitTime > 5000) {
                lastTarget = null;
            }
        }

'''+s[j:]
# Particles are forced, so that "decreased" or "minimal" particle settings don't hide them.
s,n=re.subn(r'addParticleClient\((\w+(?:\(\))?|ParticleTypes\.\w+),',r'addParticleClient(\1, true, true,',s)
assert n>=3,n
s=s.replace('            RINGS.clear();','            RINGS.clear();\n            Sparks.clear();')
open(f,'w').write(s)

f=J+'WorldVisuals.java'
sub(f,'&& Effects.RINGS.isEmpty()) return;','&& Effects.RINGS.isEmpty() && Sparks.empty()) return;')
s=open(f).read()
i=s.index('    private static void jumpCircles(')
k=s.rindex('        }\n    }\n\n',0,i)+len('        }\n')
s=s[:k]+'''
        // Quads go last: asking for another layer finishes the lines.
        if (!Sparks.empty()) {
            Sparks.render(context.consumers().getBuffer(RenderLayers.debugQuads()), entry, camera);
        }
'''+s[k:]
open(f,'w').write(s)

f=J+'ClickGui.java'
sub(f,'    private Module binding;','''    private Module binding;
    private static Cosmetics.Category category = Cosmetics.Category.HAT;''')
sub(f,'        if (editing != null) {\n            context.drawTextWithShadow','''        String hint = "ЛКМ включить, ПКМ настройки, СКМ бинд";
        if (cosmetics()) {
            cosmeticsPage(context, mouseX, mouseY, x, y, accent);
            hint = "Выбери вещь. Видно только тебе, от третьего лица (F5)";
        } else if (editing != null) {
            hint = Info.of(editing);
            context.drawTextWithShadow''')
sub(f,'                Module m = list.get(i);\n                int mx','''                Module m = list.get(i);
                if (inside(mouseX, mouseY, x + 8 + (i % 2) * 214, y + 40 + (i / 2) * 28, 210, 24)) hint = Info.of(m);
                int mx''')
sub(f,'context.drawCenteredTextWithShadow(textRenderer, "ПКМ настройки, СКМ бинд", x + W / 2, y + H + 6, 0xFF8FA3BA);','''int hintWidth = textRenderer.getWidth(hint);
        context.fill(x + (W - hintWidth) / 2 - 8, y + H + 3, x + (W + hintWidth) / 2 + 8, y + H + 17, 0xF2111A26);
        context.drawCenteredTextWithShadow(textRenderer, hint, x + W / 2, y + H + 6, 0xFFEEF4FB);''')
sub(f,'    private void row(','''    private boolean cosmetics() {
        return tab == Module.Tab.COSMETICS && search.getText().trim().isEmpty();
    }

    private void cosmeticsPage(DrawContext context, int mouseX, int mouseY, int x, int y, int accent) {
        int tx = x + 8;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = textRenderer.getWidth(c.title) + 12;
            if (c == category) context.fill(tx, y + 38, tx + w, y + 54, 0xFF1D2A3B);
            context.drawTextWithShadow(textRenderer, c.title, tx + 6, y + 42, c == category ? accent : 0xFF8FA3BA);
            tx += w + 2;
        }
        String color = "Цвет: " + Cosmetics.COLOR_NAMES[category.colorOption()];
        context.drawTextWithShadow(textRenderer, color, x + W - 8 - textRenderer.getWidth(color), y + 42, 0xFFEEF4FB);

        for (int i = 0; i <= category.items.length; i++) {
            int cx = x + 8 + (i % 4) * 107;
            int cy = y + 58 + (i / 4) * 51;
            boolean chosen = category.selected() == i;
            boolean over = inside(mouseX, mouseY, cx, cy, 103, 48);
            if (chosen) context.fill(cx - 1, cy - 1, cx + 104, cy + 49, accent);
            context.fill(cx, cy, cx + 103, cy + 48, over || chosen ? 0xFF1A2636 : 0xFF0D141E);
            if (i == 0) {
                context.drawCenteredTextWithShadow(textRenderer, "Ничего", cx + 51, cy + 20, 0xFF8FA3BA);
                continue;
            }
            context.enableScissor(cx, cy, cx + 103, cy + 37);
            Preview.draw(context, category, i - 1, Cosmetics.color(category.colorOption()), cx + 51, cy + 19, 36);
            context.disableScissor();
            context.drawCenteredTextWithShadow(textRenderer, category.items[i - 1], cx + 51, cy + 38, 0xFFEEF4FB);
        }

        if (category == Cosmetics.Category.GLASSES) {
            context.drawTextWithShadow(textRenderer, "Высота:  [-]  " + Cosmetics.glassesHeight() + "  [+]", x + 12, y + 166, 0xFFEEF4FB);
        }
    }

    private boolean cosmeticsClick(double mouseX, double mouseY, int x, int y) {
        int tx = x + 8;
        for (Cosmetics.Category c : Cosmetics.Category.values()) {
            int w = textRenderer.getWidth(c.title) + 12;
            if (inside(mouseX, mouseY, tx, y + 38, w, 16)) {
                category = c;
                return true;
            }
            tx += w + 2;
        }
        int colorWidth = textRenderer.getWidth("Цвет: " + Cosmetics.COLOR_NAMES[category.colorOption()]);
        if (inside(mouseX, mouseY, x + W - 8 - colorWidth, y + 38, colorWidth, 16)) {
            category.nextColor();
            return true;
        }
        for (int i = 0; i <= category.items.length; i++) {
            if (inside(mouseX, mouseY, x + 8 + (i % 4) * 107, y + 58 + (i / 4) * 51, 103, 48)) {
                category.select(i);
                Extras.toggled(i > 0);
                return true;
            }
        }
        if (category == Cosmetics.Category.GLASSES) {
            int minus = x + 12 + textRenderer.getWidth("Высота:  ");
            int plus = x + 12 + textRenderer.getWidth("Высота:  [-]  " + Cosmetics.glassesHeight() + "  ");
            int w = textRenderer.getWidth("[+]");
            if (inside(mouseX, mouseY, minus, y + 163, w, 14)) {
                Cosmetics.moveGlasses(-1);
                return true;
            }
            if (inside(mouseX, mouseY, plus, y + 163, w, 14)) {
                Cosmetics.moveGlasses(1);
                return true;
            }
        }
        return false;
    }

    private void row(''')
sub(f,'        if (editing != null) {\n            if (button == 0 && inside','''        if (cosmetics()) {
            if (button == 0 && cosmeticsClick(mouseX, mouseY, x, y)) return true;
        } else if (editing != null) {
            if (button == 0 && inside''')

sub('src/main/resources/fabric.mod.json','"0.7.1"','"0.8.0"')
sub('build.gradle',"version = '0.7.1'","version = '0.8.0'")
sub('index.html','"Косметика":["Шляпа","Очки","За спиной","Плащ","На плече"]','"Косметика":["Шляпы","Очки","Спина","Плащи","На плече"]')
open('RELEASE_NOTES.md','w').write('''## Что нового в 0.8.0
- Косметика переделана: подвкладки с превью, 32 вещи, цвет у каждой категории
- Атмосфера и килл-эффекты переписаны: настройки частиц игры больше их не прячут
- 4 вида килл-эффекта: взрыв, молния, душа, сердца
- Густота тумана: дымка, плотный, очень плотный
- Подсказки в меню при наведении на модуль

Косметику после обновления нужно выбрать заново.

## Установка
Нужны Fabric Loader 0.18.1+ и Fabric API для 1.21.11. Положи jar в папку `mods`, старый удали.
''')

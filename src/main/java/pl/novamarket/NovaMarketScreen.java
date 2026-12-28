package pl.novamarket;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class NovaMarketScreen extends Screen {
    private TextFieldWidget itemName, maxPrice;
    public NovaMarketScreen() { super(Text.literal("NovaMarket")); }
    @Override protected void init() {
        int cx=width/2, y=height/2-90;
        itemName=new TextFieldWidget(textRenderer,cx-105,y+30,210,20,Text.literal("Nazwa przedmiotu")); itemName.setPlaceholder(Text.literal("np. Diamentowy miecz")); addDrawableChild(itemName);
        maxPrice=new TextFieldWidget(textRenderer,cx-105,y+60,210,20,Text.literal("Maksymalna cena")); maxPrice.setPlaceholder(Text.literal("np. 25000")); addDrawableChild(maxPrice);
        addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj regułę"),b->{ try { NovaMarket.CONFIG.rules.add(new MarketConfig.Rule(itemName.getText().trim(),Double.parseDouble(maxPrice.getText().trim().replace(",",".")))); NovaMarket.CONFIG.save(); itemName.setText(""); maxPrice.setText(""); } catch(Exception ignored) {} }).dimensions(cx-105,y+90,102,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(NovaMarket.CONFIG.enabled?"AutoMarket: ON":"AutoMarket: OFF"),b->{NovaMarket.CONFIG.enabled=!NovaMarket.CONFIG.enabled; NovaMarket.CONFIG.save(); b.setMessage(Text.literal(NovaMarket.CONFIG.enabled?"AutoMarket: ON":"AutoMarket: OFF"));}).dimensions(cx+3,y+90,102,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(NovaMarket.CONFIG.autoBuy?"Auto-buy: ON":"Auto-buy: OFF"),b->{NovaMarket.CONFIG.autoBuy=!NovaMarket.CONFIG.autoBuy; NovaMarket.CONFIG.save(); b.setMessage(Text.literal(NovaMarket.CONFIG.autoBuy?"Auto-buy: ON":"Auto-buy: OFF"));}).dimensions(cx-105,y+118,102,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz i zamknij"),b->{NovaMarket.CONFIG.save(); close();}).dimensions(cx+3,y+118,102,20).build());
    }
    @Override public void render(DrawContext c,int mouseX,int mouseY,float delta) {
        renderBackground(c,mouseX,mouseY,delta); super.render(c,mouseX,mouseY,delta);
        int cx=width/2,y=height/2-90; c.drawCenteredTextWithShadow(textRenderer,"NovaMarket",cx,y,0xFFB88CFF);
        c.drawTextWithShadow(textRenderer,"Przedmiot",cx-105,y+17,0xFFAAAAAA); c.drawTextWithShadow(textRenderer,"Maks. cena",cx-105,y+47,0xFFAAAAAA);
        c.drawTextWithShadow(textRenderer,"Reguły: "+NovaMarket.CONFIG.rules.size()+"  |  Skanowanie: "+NovaMarket.CONFIG.scanDelayMs+" ms",cx-105,y+150,0xFFDDDDDD);
        int yy=y+166; for(int i=0;i<Math.min(5,NovaMarket.CONFIG.rules.size());i++){MarketConfig.Rule r=NovaMarket.CONFIG.rules.get(i); c.drawTextWithShadow(textRenderer,(i+1)+". "+r.itemName+" ≤ "+r.maxPrice,cx-105,yy,0xFFE0E0E0); yy+=12;}
    }
    @Override public boolean shouldPause(){return false;}
}

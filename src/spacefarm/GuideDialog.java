package spacefarm;

import javax.swing.*;
import java.awt.*;

/** In-game "How to Play" guide: a one-screen cheat sheet, then the science behind it. */
public final class GuideDialog {
    private GuideDialog() {}

    public static void show(Window owner) {
        JDialog d = new JDialog(owner, "How to Play — Space Farm", Dialog.ModalityType.APPLICATION_MODAL);
        UiKit.fitToScreen(d, 620, 780);
        d.setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // Swing's HTML renderer mis-measures bold runs (they overlap the next word),
        // so keywords are highlighted with colour instead of weight.
        JEditorPane text = new JEditorPane("text/html",
            html().replace("<b>", "<span class=\"k\">").replace("</b>", "</span>"));
        text.setEditable(false);
        // Let Swing lay out the HTML with the component font (avoids bold text overlapping)
        text.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        text.setFont(Theme.FONT_BODY);
        text.setBackground(Theme.GAUGE_BG);
        text.setBorder(BorderFactory.createEmptyBorder(6, 14, 14, 14));
        text.setCaretPosition(0);
        root.add(UiKit.scroll(text), BorderLayout.CENTER);

        UiKit.FlatButton close = new UiKit.FlatButton("Got it", null, Theme.ACCENT_BLUE).primary();
        close.setFont(Theme.FONT_HEADER);
        close.setBorder(BorderFactory.createEmptyBorder(8, 26, 8, 26));
        close.addActionListener(e -> d.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.getRootPane().setDefaultButton(close);
        d.setVisible(true);
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String html() {
        String body = hex(Theme.TEXT_PRIMARY), dim = hex(Theme.TEXT_SECONDARY),
               blue = hex(Theme.ACCENT_BLUE), green = hex(Theme.ACCENT_GREEN),
               yellow = hex(Theme.ACCENT_YELLOW), red = hex(Theme.ACCENT_RED);
        return """
            <html><head><style>
              body { color: %s; }
              h2   { font-size: 14pt; color: %s; margin-top: 14px; margin-bottom: 4px; }
              h3   { font-size: 12pt; color: #9bd8ff; margin-top: 12px; margin-bottom: 2px; }
              p    { margin-top: 4px; margin-bottom: 4px; }
              ul   { margin-top: 2px; margin-bottom: 2px; margin-left: 18px; }
              li   { margin-bottom: 4px; }
              .k   { color: #9bd8ff; }
              .dim { color: %s; }
              .ok  { color: %s; }
              .warn{ color: %s; }
              .bad { color: %s; }
              td   { color: %s; padding: 4px 14px 4px 0; }
            </style></head><body>

            <h2>Goal</h2>
            <p>Keep the plants alive until the mission ends. Every time growth hits 100%%
            you harvest food. Your grade (A&ndash;F) is how much food you grew.</p>
            <p class="dim">Space = pause &nbsp;&middot;&nbsp; 1 / 2 / 3 = speed 1&times; / 2&times; / 4&times;</p>

            <h2>Watch the top bar</h2>
            <p><span class="ok">Green</span> = fine &nbsp;&middot;&nbsp;
               <span class="warn">Yellow</span> = check soon &nbsp;&middot;&nbsp;
               <span class="bad">Red</span> = act now</p>
            <p class="dim">The Life Support Monitor tells you what's wrong.</p>

            <h2>What to press</h2>
            <table>
              <tr><td>O&#8322; above 24.5%%</td>           <td>&rarr; <b>Collect O&#8322;</b></td></tr>
              <tr><td>O&#8322; below 18%%</td>             <td>&rarr; <b>Make O&#8322;</b></td></tr>
              <tr><td>CO&#8322; above 2,750 ppm</td>       <td>&rarr; <b>Vent CO&#8322;</b></td></tr>
              <tr><td>Water below 50 L</td>               <td>&rarr; <b>Refill Water</b></td></tr>
              <tr><td>Nutrients below 0.6 mS/cm</td>      <td>&rarr; <b>Dose Nutrients</b></td></tr>
              <tr><td>Device below 40%% or red button</td><td>&rarr; <b>Repair</b> it</td></tr>
            </table>

            <h2>Good to know</h2>
            <ul>
              <li>In Earth's shadow the lights get dimmer, so plants grow slower. That's normal.</li>
              <li>CO&#8322; keeps rising or it's getting hot? <b>Repair the recycler.</b></li>
              <li>Pump broken = plants get no water, even if the tank is full.</li>
              <li>More plants isn't always better: the crew only breathe out so much CO&#8322;.</li>
            </ul>

            <p class="dim">&darr; Scroll down for the science behind it.</p>

            <hr>
            <h2>The science behind it</h2>
            <p>A space station is a <b>closed system</b>: nothing comes in or out for free.
            The crew breathe O&#8322; and breathe out CO&#8322;. Plants do the opposite.
            Get the balance wrong and both suffer. That's what this simulator is about.</p>

            <h3>Photosynthesis</h3>
            <p class="dim">Plants use light to turn CO&#8322; and water into sugar, and release O&#8322;.
            No light, no CO&#8322; or no water means no growth.</p>

            <h3>Water and nutrients</h3>
            <p class="dim">There's no soil in space. Hydroponic plants get water and minerals
            (nitrogen, phosphorus, potassium) from a liquid that a pump brings to the roots.
            That's why a broken pump starves them even if the tank is full.</p>

            <h3>Too much O&#8322;</h3>
            <p class="dim">High O&#8322; slows plants down (<b>photorespiration</b>: O&#8322; gets in the way
            of CO&#8322; inside the leaf), and it's a fire hazard. Extra O&#8322; is stored in tanks for later.</p>

            <h3>CO&#8322;: not too little, not too much</h3>
            <p class="dim">Plants need CO&#8322; to grow; growth is fastest up to about 1,500 ppm (Earth's air has ~420 ppm).
            Above ~4,000 ppm it becomes toxic for crew and plants. On a real station, <b>CO&#8322; scrubbers</b>
            clean it out of the air. That's the recycler here. In a sealed station the crew's breath is the plants'
            only CO&#8322; source, so too many plants run short.</p>

            <h3>Making oxygen from water</h3>
            <p class="dim">Electricity can split water into hydrogen and oxygen (<b>electrolysis</b>: 2H&#8322;O &rarr; 2H&#8322; + O&#8322;).
            The ISS makes most of its oxygen this way. It costs water and power, so use it when O&#8322; runs low.</p>

            <h3>Day and night in orbit</h3>
            <p class="dim">The ISS circles Earth every ~90 minutes (36 seconds in this game), so it gets about
            16 sunrises a day. In Earth's shadow, solar panels make no power and the lights run on the battery.</p>

            <h3>Temperature</h3>
            <p class="dim">Plants like 18&ndash;27&deg;C. Sunlight heats the station and the cooling loop
            carries the heat away. Without it the cabin overheats.</p>

            <h3>The units on screen</h3>
            <ul>
              <li><b>ppm</b> (parts per million): how much CO&#8322; is in the air.</li>
              <li><b>O&#8322; %%</b>: share of the air that is oxygen. Earth air is 21%%.</li>
              <li><b>mS/cm (EC)</b>: electrical conductivity of the nutrient solution. More dissolved minerals = higher EC.</li>
              <li><b>&micro;mol/m&sup2;/s (PPFD)</b>: how much light usable for photosynthesis hits the leaves.</li>
            </ul>

            <h3>Space hazards</h3>
            <p class="dim"><b>Solar flares</b> are bursts of radiation from the Sun that damage cells and electronics.
            <b>Micrometeorites</b> are tiny, very fast space rocks that can damage equipment.</p>

            <h3>Why it matters</h3>
            <p class="dim">A trip to Mars takes years, and you can't resupply from Earth that often.
            Growing food in a closed loop like this one is how future crews could survive.</p>
            </body></html>
            """.formatted(body, blue, dim, green, yellow, red, body);
    }
}

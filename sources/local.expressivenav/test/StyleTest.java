package local.expressivenav;

import dev.nextgram.plugin.v1.host.MainNavigationStyle;

public class StyleTest {
    public static void main(String[] args) {
        for (int mask = 0; mask < 8; mask++) {
            boolean floating = (mask & 1) != 0;
            boolean tall = (mask & 2) != 0;
            boolean drag = (mask & 4) != 0;
            MainNavigationStyle s = ExpressiveNav.style(floating, tall, drag);
            assert s.visualStyle() == MainNavigationStyle.VisualStyle.MATERIAL_3;
            assert s.widthDp() == (floating ? 0 : -1);
            assert s.placement() == (floating ? MainNavigationStyle.Placement.FLOATING
                    : MainNavigationStyle.Placement.DOCKED);
            assert s.heightDp() == (tall ? 80 : 64);
            assert s.floatingMarginDp() == (floating ? 12 : 0);
            assert s.dragSelectedTab() == drag;
        }
        for (int i=0; i<4; i++) {
            boolean news=(i&1)!=0, calls=(i&2)!=0;
            int[] pages=NavScreen.order(news,calls);
            int[][] expected={{0,1,3,4},{0,3,4,5},{0,1,2,3,4},{0,3,4,5}};
            assert pages.length==expected[i].length;
            int mask=0;
            for(int pos=0;pos<pages.length;pos++) {
                int page=pages[pos];
                if(page>=0) mask|=1<<page;
                assert NavScreen.icon(page,news,calls)==expected[i][pos];
            }
            assert mask==15;
            for(int r=-1;r<=18;r++) assert Preview.radius(r)==Math.min(17,Math.max(0,r));
            float[] curve=Art.CONTOURS[i];
            assert curve.length>0 && curve.length%6==0;
            for(float v:curve) assert Math.abs(v)<1.2;
        }
        for (int h : new int[]{64,80,192,240}) {
            assert NavScreen.cornerRadius(true,h)==h/2f;
            assert NavScreen.cornerRadius(false,h)==0;
        }
        assert Preview.next(0)==5 && Preview.next(5)==11 && Preview.next(11)==17 && Preview.next(17)==0;
        System.out.println("8 styles, 17 positions, radius and 4 contours OK");
    }
}

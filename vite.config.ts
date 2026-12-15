import { defineConfig } from 'vite';
import aitDevtools from '@apps-in-toss/devtools/unplugin';

export default defineConfig({
  plugins: [aitDevtools.vite()],
  // GitHub Pages(https://<계정>.github.io/<repo>/) 처럼 하위 경로에 올려도
  // 자산(js/css/이미지) 경로가 깨지지 않도록 상대 경로로 빌드한다.
  // `.ait` 번들(토스 앱 웹뷰)은 항상 루트에서 열리므로 상대 경로가 그대로 유효하다.
  base: './',
});

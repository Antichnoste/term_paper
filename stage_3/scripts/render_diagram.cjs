// Преобразуем редактируемую SVG-диаграмму в иллюстрацию отчета и служебное превью.
const fs = require('fs');
const path = require('path');
const sharp = require(process.env.SHARP_MODULE || 'sharp');
const root = path.resolve(__dirname, '..');

(async () => {
    const source = path.join(root, 'docs/class-architecture.svg');

    await sharp(source, { density: 200 })
        .png()
        .toFile(path.join(root, 'docs/class-architecture.png'));

    await sharp(source)
        .resize({ width: 1470 })
        .png()
        .toFile(path.join(root, 'work/class-architecture-preview.png'));

    console.log('Rendered class architecture');
})();

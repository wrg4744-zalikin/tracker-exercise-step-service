import typescript from '@rollup/plugin-typescript';

export default [
  {
    input: 'src/index.ts',
    output: [
      { file: 'dist/plugin.cjs.js', format: 'cjs', sourcemap: true, exports: 'named' },
      { file: 'dist/esm/index.js', format: 'es', sourcemap: true }
    ],
    plugins: [typescript({ tsconfig: './tsconfig.json', declaration: true, declarationDir: 'dist/esm' })],
    external: ['@capacitor/core']
  }
];
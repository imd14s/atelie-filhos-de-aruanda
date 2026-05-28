/* eslint-disable @typescript-eslint/no-require-imports */
// eslint-disable-next-line @typescript-eslint/no-unused-vars
const { vi } = require('./vitestMock'); // Reutiliza a lógica se necessário, mas Jest usa o global

module.exports = {
  describe: global.describe,
  it: global.it,
  test: global.test,
  expect: global.expect,
  beforeEach: global.beforeEach,
  afterEach: global.afterEach,
  beforeAll: global.beforeAll,
  afterAll: global.afterAll,
  vi: {
    fn: (...args) => jest.fn(...args),
    mock: (path, factory) => jest.mock(path, factory),
    clearAllMocks: () => jest.clearAllMocks(),
    mocked: (item) => item,
  }
};

jest.mock('@notifee/react-native', () => ({
  __esModule: true,
  default: {
    requestPermission: jest.fn().mockResolvedValue({}),
    createChannel: jest.fn().mockResolvedValue('pigeon'),
    displayNotification: jest.fn().mockResolvedValue('id'),
    cancelAllNotifications: jest.fn().mockResolvedValue(undefined),
  },
  AndroidImportance: { HIGH: 4 },
  AndroidStyle: { BIGTEXT: 1 },
}));
jest.mock('react-native-blob-util', () => ({
  __esModule: true,
  default: {
    config: () => ({ fetch: jest.fn().mockResolvedValue({ info: () => ({ status: 404 }), text: async () => '' }) }),
    fs: { dirs: { CacheDir: '/tmp' } },
    android: { actionViewIntent: jest.fn() },
  },
}));

import { AppRegistry } from 'react-native';
import App from '../App';
AppRegistry.registerComponent('Toto', () => App);
AppRegistry.runApplication('Toto', { rootTag: document.getElementById('root') });

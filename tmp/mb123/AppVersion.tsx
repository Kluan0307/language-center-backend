import Constants from 'expo-constants';
import {Text} from 'react-native';
import {textStyles} from './ui';
export function AppVersion(){const version=Constants.expoConfig?.version;const build=Constants.expoConfig?.android?.versionCode;return <Text style={[textStyles.body,{textAlign:'center'}]}>Language Center · {version?'Phiên bản '+version:'Chưa xác định phiên bản'}{build?' ('+build+')':''}</Text>;}

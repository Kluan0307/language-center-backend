import {router} from 'expo-router';
import {Ionicons} from '@expo/vector-icons';
import {Pressable,Text,View} from 'react-native';
import {theme as t} from '../../theme/tokens';
import {SectionTitle} from '../../components/ui';
const actions=[{target:'grades',label:'Điểm số',icon:'stats-chart-outline'},{target:'attendance',label:'Chuyên cần',icon:'checkmark-circle-outline'},{target:'documents',label:'Tài liệu',icon:'document-text-outline'}] as const;
export function QuickLearning(){return <View style={{gap:12}}><SectionTitle title="Truy cập nhanh"/><View style={{flexDirection:'row',flexWrap:'wrap',gap:10}}>{actions.map(action=><Pressable key={action.target} accessibilityRole="button" accessibilityLabel={'Xem '+action.label.toLowerCase()} accessibilityHint="Chọn lớp học của bạn" onPress={()=>router.navigate({pathname:'/learning',params:{open:action.target,group:'CURRENT',page:'0'}})} style={({pressed})=>({flexGrow:1,flexBasis:88,minHeight:88,alignItems:'center',justifyContent:'center',gap:8,padding:10,borderRadius:14,backgroundColor:pressed?t.colors.primaryLight:t.colors.surface,borderColor:t.colors.border,borderWidth:1})}><Ionicons name={action.icon} size={24} color={t.colors.primary}/><Text style={{fontSize:14,lineHeight:21,color:t.colors.text,fontWeight:'600',textAlign:'center'}}>{action.label}</Text></Pressable>)}</View></View>;}

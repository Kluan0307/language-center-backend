import {useLocalSearchParams,router} from 'expo-router';
import {Pressable,Text,View} from 'react-native';
import {Ionicons} from '@expo/vector-icons';
import {Button,Card,Heading,Screen,SegmentedControl,StateView,textStyles} from '../../components/ui';
import {Badge,Pagination} from '../../components/Details';
import {useStudentQuery} from '../../features/learning/useStudentQuery';
import type {Enrollment} from '../../features/learning/types';
import {studyLabels} from '../../features/learning/types';
import {displayDate} from '../../features/learning/utils';
import {learningTarget,learningTargets,learningDestination} from '../../features/learning/navigation';
import type {LearningTarget} from '../../features/learning/navigation';
import type {PageResponse} from '../../types/api';
import {theme as t} from '../../theme/tokens';
const shortcuts=[{target:'grades',title:'Điểm số',icon:'stats-chart-outline'},{target:'attendance',title:'Chuyên cần',icon:'checkmark-circle-outline'},{target:'documents',title:'Tài liệu',icon:'document-text-outline'}] as const;
export default function Learning(){
 const params=useLocalSearchParams();const target=learningTarget(params.open);const group=params.group==='HISTORY'?'HISTORY':'CURRENT';const raw=Number(params.page??0),page=Number.isSafeInteger(raw)&&raw>=0&&raw<100000?raw:0;
 const query=useStudentQuery<PageResponse<Enrollment>>('/academic/student/me/enrollments?group='+group+'&page='+page+'&size=20');
 function open(enrollment:Enrollment,destination:LearningTarget|null){const path=learningDestination(destination,enrollment.id);if(!path)return;if(target)router.setParams({open:undefined});router.push(path);}
 return <Screen onRefresh={query.reload} refreshing={query.fetching}>
  {target&&<><Heading title={'Chọn lớp để xem '+learningTargets[target]}/><Button secondary title="Xem thông tin các lớp" onPress={()=>router.setParams({open:undefined})}/></>}
  <SegmentedControl value={group} options={[{value:'CURRENT',label:'Lớp hiện tại'},{value:'HISTORY',label:'Lịch sử học'}]} onChange={value=>router.setParams({group:value,page:'0'})}/>
  <Text style={textStyles.body}>{group==='CURRENT'?'Các lớp đang học hoặc bảo lưu của bạn.':'Các lớp trước đây và kết quả đã được công bố.'}</Text>
  {query.loading?<StateView loading title="Đang tải lớp học" description="Vui lòng chờ."/>:query.error?<StateView title="Chưa tải được lớp học" description={query.error} action={{title:'Thử lại',onPress:query.reload}}/>:!query.data?.content.length?<Card><StateView title="Chưa có lớp trong mục này" description="Chọn mục khác hoặc liên hệ trung tâm để kiểm tra đăng ký." icon="school-outline" action={{title:'Liên hệ trung tâm',onPress:()=>router.push('/contact')}}/></Card>:
   <>{query.data.content.map(enrollment=><Card key={enrollment.id}>
    <Pressable accessibilityRole="button" accessibilityLabel={target?'Chọn lớp '+enrollment.className+' để xem '+learningTargets[target]:'Mở lớp '+enrollment.className+', '+enrollment.classCode} onPress={()=>open(enrollment,target)} style={({pressed})=>({opacity:pressed?.65:1,gap:10,minHeight:48})}>
     <View style={{flexDirection:'row',alignItems:'center',gap:12}}><View style={{flex:1,gap:4}}><Text style={textStyles.section}>{enrollment.className}</Text><Text style={textStyles.body}>{enrollment.courseName} · {enrollment.classCode}</Text></View><Ionicons name="chevron-forward" size={20} color={t.colors.muted}/></View>
     <Badge label={studyLabels[enrollment.status]} tone={enrollment.status==='RESERVED'?'warning':'info'}/><Text style={textStyles.body}>{enrollment.branch.name} · {enrollment.teacherName||'Chưa phân công giáo viên'}</Text><Text style={textStyles.body}>{displayDate(enrollment.startDate)} – {displayDate(enrollment.endDate)}</Text>
    </Pressable>
    {!target&&<View style={{flexDirection:'row',flexWrap:'wrap',gap:8}}>{shortcuts.map(action=><Pressable key={action.target} accessibilityRole="button" accessibilityLabel={'Xem '+action.title.toLowerCase()+' lớp '+enrollment.className} onPress={()=>open(enrollment,action.target)} style={({pressed})=>({minHeight:48,flexGrow:1,flexBasis:80,alignItems:'center',justifyContent:'center',gap:4,padding:8,borderRadius:10,backgroundColor:pressed?t.colors.border:t.colors.primaryLight})}><Ionicons name={action.icon} size={19} color={t.colors.primary}/><Text style={{fontSize:13,lineHeight:20,textAlign:'center',color:t.colors.primary,fontWeight:'600'}}>{action.title}</Text></Pressable>)}</View>}
   </Card>)}<Pagination page={page} totalPages={query.data.totalPages} onChange={value=>router.setParams({page:String(value)})}/></>}
 </Screen>;
}

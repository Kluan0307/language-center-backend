export type LearningTarget='grades'|'attendance'|'documents';
export const learningTargets:Record<LearningTarget,string>={grades:'điểm và kết quả',attendance:'chuyên cần',documents:'tài liệu'};
export function learningTarget(value:unknown):LearningTarget|null{return typeof value==='string'&&Object.prototype.hasOwnProperty.call(learningTargets,value)?value as LearningTarget:null;}
export function learningDestination(target:LearningTarget|null,id:number|string):string|null{
 const value=String(id);if(!/^[1-9]\d*$/.test(value)||!Number.isSafeInteger(Number(value)))return null;
 return target==='documents'?'/documents?enrollmentId='+value:target?'/'+target+'/'+value:'/enrollments/'+value;
}

import {ApiError} from '../../lib/api/client';
export type ConnectionFeedback={connected:boolean;message:string};
export async function checkConnection(request:(path:string,options:{authenticated:false;signal?:AbortSignal})=>Promise<unknown>,signal?:AbortSignal):Promise<ConnectionFeedback>{
 try{await request('/auth/me',{authenticated:false,signal});return {connected:true,message:'Máy chủ đã phản hồi. Hãy đăng nhập để xác minh tài khoản.'};}
 catch(error){if(error instanceof ApiError){if(error.kind==='cancelled')throw error;if(error.status===401)return {connected:true,message:'Đã kết nối máy chủ đăng nhập. Bạn có thể thử đăng nhập.'};if(error.kind==='configuration')return {connected:false,message:'Ứng dụng chưa có địa chỉ máy chủ hợp lệ. Liên hệ trung tâm để kiểm tra hoặc cập nhật bản cài.'};if(error.status===403)return {connected:false,message:'Máy chủ từ chối truy cập. Liên hệ trung tâm để kiểm tra kết nối.'};if(error.status===404||error.kind==='invalid-response')return {connected:false,message:'Chưa xác minh được máy chủ đăng nhập. Liên hệ trung tâm để kiểm tra cấu hình.'};}
 return {connected:false,message:'Chưa kết nối được máy chủ đăng nhập. Kiểm tra Internet và thử lại; nếu vẫn lỗi, liên hệ trung tâm.'};}
}

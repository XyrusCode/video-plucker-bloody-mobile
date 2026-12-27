import { NativeModule, requireNativeModule } from 'expo';

declare class PluckEngineModule extends NativeModule<{}> {}

export default requireNativeModule<PluckEngineModule>('PluckEngine');

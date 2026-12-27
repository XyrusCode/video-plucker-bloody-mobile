import { registerWebModule, NativeModule } from 'expo';

// PluckEngineModule is not available on the web platform.
class PluckEngineModule extends NativeModule<{}> {}

export default registerWebModule(PluckEngineModule, 'PluckEngineModule');

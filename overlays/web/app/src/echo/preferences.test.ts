import {describe,it,expect} from 'vitest';
import {echoPreferences} from './preferences';
describe('ECHO saved appearance preferences',()=>{
 it('keeps opening animation disabled across a settings reload',()=>expect(echoPreferences({opening:false,glass:'Frosted',intensity:65})).toEqual({opening:false,glass:'Frosted',intensity:65}));
 it('bounds invalid saved lens intensity and falls back from old style names',()=>{expect(echoPreferences({glass:'Legacy',intensity:Infinity})).toEqual({glass:'Liquid',intensity:85,opening:true});expect(echoPreferences({intensity:-3}).intensity).toBe(20);expect(echoPreferences({intensity:900}).intensity).toBe(100);});
});

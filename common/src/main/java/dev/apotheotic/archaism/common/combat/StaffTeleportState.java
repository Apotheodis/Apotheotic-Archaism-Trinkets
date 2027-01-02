package dev.apotheotic.archaism.common.combat;

import dev.apotheotic.archaism.common.state.SourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Persistent cross-respawn storage for source staff death and spawn destinations. */
public final class StaffTeleportState {
    private static final String DEATH_X = "archaism:staff_death_x", DEATH_Y = "archaism:staff_death_y", DEATH_Z = "archaism:staff_death_z";
    private static final String SPAWN_X = "archaism:staff_spawn_x", SPAWN_Y = "archaism:staff_spawn_y", SPAWN_Z = "archaism:staff_spawn_z";
    private static final String DEATH_DIM = "archaism_staff_death_dimension_", SPAWN_DIM = "archaism_staff_spawn_dimension_";
    private StaffTeleportState() {}

    public static void recordDeath(SourceDynamicPropertyStore s,double x,double y,double z,String d,Set<String> tags,Consumer<String> add,Consumer<String> remove){record(s,x,y,z,d,DEATH_X,DEATH_Y,DEATH_Z,DEATH_DIM,tags,add,remove);}
    public static void recordSpawn(SourceDynamicPropertyStore s,double x,double y,double z,String d,Set<String> tags,Consumer<String> add,Consumer<String> remove){record(s,x,y,z,d,SPAWN_X,SPAWN_Y,SPAWN_Z,SPAWN_DIM,tags,add,remove);}
    public static Position death(SourceDynamicPropertyStore s,Set<String> tags){return read(s,DEATH_X,DEATH_Y,DEATH_Z,DEATH_DIM,tags);}
    public static Position spawn(SourceDynamicPropertyStore s,Set<String> tags){return read(s,SPAWN_X,SPAWN_Y,SPAWN_Z,SPAWN_DIM,tags);}
    public static void clearDeath(SourceDynamicPropertyStore s,Set<String> tags,Consumer<String> remove){clear(s,DEATH_X,DEATH_Y,DEATH_Z,DEATH_DIM,tags,remove);}
    public static void clearSpawn(SourceDynamicPropertyStore s,Set<String> tags,Consumer<String> remove){clear(s,SPAWN_X,SPAWN_Y,SPAWN_Z,SPAWN_DIM,tags,remove);}
    public static void copyPersistentTags(Set<String> oldTags,Set<String> newTags,Consumer<String> add,Consumer<String> remove){
        for(String tag:new HashSet<>(newTags))if(persistent(tag))remove.accept(tag);
        for(String tag:oldTags)if(persistent(tag))add.accept(tag);
    }
    private static boolean persistent(String t){return TaggedSourceDynamicPropertyStore.isManagedTag(t)||t.startsWith(DEATH_DIM)||t.startsWith(SPAWN_DIM);}
    private static void record(SourceDynamicPropertyStore s,double x,double y,double z,String d,String kx,String ky,String kz,String prefix,Set<String> tags,Consumer<String> add,Consumer<String> remove){
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||d==null||d.isBlank())return;
        s.setNumber(kx,x);s.setNumber(ky,y);s.setNumber(kz,z);removeDim(tags,prefix,remove);
        add.accept(prefix+Base64.getUrlEncoder().withoutPadding().encodeToString(d.getBytes(StandardCharsets.UTF_8)));
    }
    private static Position read(SourceDynamicPropertyStore s,String kx,String ky,String kz,String prefix,Set<String> tags){
        String d=null;for(String tag:tags)if(tag.startsWith(prefix)){try{d=new String(Base64.getUrlDecoder().decode(tag.substring(prefix.length())),StandardCharsets.UTF_8);}catch(IllegalArgumentException e){return null;}break;}
        Double x=s.getNumberOrNull(kx),y=s.getNumberOrNull(ky),z=s.getNumberOrNull(kz);
        return d==null||d.isBlank()||x==null||y==null||z==null||!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)?null:new Position(x,y,z,d);
    }
    private static void clear(SourceDynamicPropertyStore s,String kx,String ky,String kz,String prefix,Set<String> tags,Consumer<String> remove){s.remove(kx);s.remove(ky);s.remove(kz);removeDim(tags,prefix,remove);}
    private static void removeDim(Set<String> tags,String prefix,Consumer<String> remove){for(String tag:new HashSet<>(tags))if(tag.startsWith(prefix))remove.accept(tag);}
    public record Position(double x,double y,double z,String dimension){}
}
